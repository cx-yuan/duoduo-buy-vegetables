package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.order.OrderItemVo;
import com.ddmc.service.dto.refund.OrderBatchInfoRow;
import com.ddmc.service.dto.refund.RefundApplyCommand;
import com.ddmc.service.dto.refund.RefundApplyInfoVo;
import com.ddmc.service.dto.refund.RefundApplyResultVo;
import com.ddmc.service.dto.refund.RefundDetailVo;
import com.ddmc.service.dto.refund.RefundListItemVo;
import com.ddmc.service.dto.refund.RefundListQuery;
import com.ddmc.service.dto.refund.RefundPageVo;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdRefund;
import com.ddmc.service.model.User;
import com.ddmc.service.service.IRefundService;
import com.ddmc.service.support.OrderConstants;
import com.ddmc.service.support.RefundConstants;
import com.ddmc.service.support.RefundProofStorage;
import com.ddmc.service.support.RefundRuleSupport;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 消费者售后退款服务实现（C12）
 *
 * <p>仅支持整单全额退款；退款金额 = 实付金额 - 已退款金额，不信任客户端金额；
 * 申请使用订单行锁串行化，同一订单同时仅允许一条待审核或审核通过的退款申请；
 * 审核拒绝后可重新申请，原记录保留；提交申请不修改订单/支付状态、不返还库存。</p>
 */
@Service
@Slf4j
public class RefundServiceImpl implements IRefundService {

    private static final int USER_STATUS_NORMAL = 1;
    private static final int MAX_REFUND_NO_ATTEMPTS = RefundConstants.MAX_REFUND_NO_ATTEMPTS;
    private static final DateTimeFormatter REFUND_NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");
    private static final DateTimeFormatter DATE_FORMATTER = OrderConstants.DATE_FORMATTER;
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    @Resource
    private UserMapper userMapper;
    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private DdRefundMapper ddRefundMapper;
    @Resource
    private DdDeliveryBatchOrderMapper ddDeliveryBatchOrderMapper;
    @Resource
    private RefundProofStorage refundProofStorage;

    // ==================== 退款申请页信息 ====================

    @Override
    public RefundApplyInfoVo getRefundApplyInfo(Long userId, Long orderId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (orderId == null) {
            throw new BusinessException("订单ID不能为空");
        }
        DdOrder order = ddOrderMapper.selectOne(Wrappers.<DdOrder>lambdaQuery()
                .eq(DdOrder::getId, orderId)
                .eq(DdOrder::getUserId, userId)
                .last("limit 1"));
        if (order == null) {
            throw new BusinessException("订单不存在或无权查看");
        }
        long paid = safeAmount(order.getPaidAmountCent());
        long refunded = safeAmount(order.getRefundAmountCent());
        long refundable = Math.max(0L, paid - refunded);
        DdRefund activeRefund = ddRefundMapper.selectActiveByOrderId(order.getId());
        String blockReason = RefundRuleSupport.resolveApplyBlockReason(
                order.getOrderStatus(), order.getPayStatus(), refundable, activeRefund != null);
        RefundApplyInfoVo vo = new RefundApplyInfoVo();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setPaidAmountCent(order.getPaidAmountCent());
        vo.setRefundableAmountCent(refundable);
        vo.setPickupPointName(order.getPickupPointName());
        vo.setPickupDate(formatPickupDate(order.getPickupDate()));
        vo.setTotalQuantity(order.getTotalQuantity());
        vo.setCanApply(blockReason == null);
        vo.setBlockReason(blockReason);
        vo.setItems(loadOrderItemVos(order.getId()));
        return vo;
    }

    // ==================== 提交退款申请 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public RefundApplyResultVo applyRefund(Long userId, RefundApplyCommand command) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (command == null || command.getOrderId() == null) {
            throw new BusinessException("订单ID不能为空");
        }
        String reason = command.getReason() == null ? "" : command.getReason().trim();
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("退款原因不能为空");
        }
        if (reason.length() > RefundConstants.MAX_REASON_LENGTH) {
            throw new BusinessException("退款原因长度不能超过" + RefundConstants.MAX_REASON_LENGTH + "个字符");
        }
        String description = command.getDescription() == null ? "" : command.getDescription().trim();
        if (description.length() > RefundConstants.MAX_DESCRIPTION_LENGTH) {
            throw new BusinessException("退款说明长度不能超过" + RefundConstants.MAX_DESCRIPTION_LENGTH + "个字符");
        }
        List<String> proofPaths = normalizeProofPaths(command.getImageUrls());
        refundProofStorage.validateConsumerProofPaths(userId, proofPaths);

        // 锁顺序：user -> order（与下单/取消一致），订单行锁串行化同一订单退款申请
        User user = userMapper.lockById(userId);
        if (user == null || !Objects.equals(user.getStatus(), USER_STATUS_NORMAL)) {
            throw new BusinessException("账号不存在或已被禁用，请联系客服");
        }
        DdOrder order = ddOrderMapper.lockByIdAndUserId(command.getOrderId(), userId);
        if (order == null) {
            throw new BusinessException("订单不存在或无权操作");
        }
        long paid = safeAmount(order.getPaidAmountCent());
        long refunded = safeAmount(order.getRefundAmountCent());
        long refundable = paid - refunded;
        DdRefund activeRefund = ddRefundMapper.selectActiveByOrderId(order.getId());
        String blockReason = RefundRuleSupport.resolveApplyBlockReason(
                order.getOrderStatus(), order.getPayStatus(), refundable, activeRefund != null);
        if (blockReason != null) {
            throw new BusinessException(blockReason);
        }
        if (refundable <= 0 || refundable > paid) {
            throw new BusinessException("订单可退金额异常，暂不可申请退款");
        }
        Date now = new Date();
        DdRefund refund = insertRefundWithUniqueNo(order.getId(), userId, refundable, reason,
                StringUtils.hasText(description) ? description : null, serializeProofPaths(proofPaths), now);
        log.info("消费者提交退款申请, refundId={}, refundNo={}, orderId={}, userId={}, amount={}",
                refund.getId(), refund.getRefundNo(), order.getId(), userId, refundable);
        RefundApplyResultVo result = new RefundApplyResultVo();
        result.setRefundId(refund.getId());
        result.setRefundNo(refund.getRefundNo());
        result.setStatus(refund.getStatus());
        result.setRefundAmountCent(refund.getRefundAmountCent());
        result.setCreateTime(refund.getCreateTime());
        return result;
    }

    // ==================== 我的售后记录 ====================

    @Override
    public RefundPageVo selectMyRefunds(Long userId, RefundListQuery query) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        Integer status = query == null ? null : query.getStatus();
        if (status != null && !RefundConstants.isValidStatus(status)) {
            throw new BusinessException("退款状态筛选不合法");
        }
        int pageNum = query == null || query.getPageNum() == null || query.getPageNum() < 1 ? 1 : query.getPageNum();
        int pageSize = query == null || query.getPageSize() == null || query.getPageSize() < 1
                ? OrderConstants.DEFAULT_PAGE_SIZE : query.getPageSize();
        if (pageSize > OrderConstants.MAX_PAGE_SIZE) {
            pageSize = OrderConstants.MAX_PAGE_SIZE;
        }
        Page<DdRefund> page = new Page<>(pageNum, pageSize);
        page.setOptimizeCountSql(false);
        IPage<DdRefund> result = ddRefundMapper.selectPage(page, Wrappers.<DdRefund>lambdaQuery()
                .eq(DdRefund::getUserId, userId)
                .eq(status != null, DdRefund::getStatus, status)
                .orderByDesc(DdRefund::getCreateTime)
                .orderByDesc(DdRefund::getId));
        List<DdRefund> refunds = result == null || result.getRecords() == null
                ? new ArrayList<>() : result.getRecords();
        long total = result == null ? 0L : result.getTotal();

        List<RefundListItemVo> rows = new ArrayList<>();
        if (!refunds.isEmpty()) {
            List<Long> orderIds = new ArrayList<>();
            for (DdRefund refund : refunds) {
                if (refund.getOrderId() != null && !orderIds.contains(refund.getOrderId())) {
                    orderIds.add(refund.getOrderId());
                }
            }
            Map<Long, DdOrder> orderMap = loadOrderMap(orderIds);
            Map<Long, List<OrderItemVo>> itemMap = loadOrderItemMap(orderIds);
            Map<Long, OrderBatchInfoRow> batchMap = loadBatchInfoMap(orderIds);
            for (DdRefund refund : refunds) {
                DdOrder order = orderMap.get(refund.getOrderId());
                RefundListItemVo row = new RefundListItemVo();
                row.setRefundId(refund.getId());
                row.setRefundNo(refund.getRefundNo());
                row.setOrderId(refund.getOrderId());
                row.setRefundAmountCent(refund.getRefundAmountCent());
                row.setStatus(refund.getStatus());
                row.setReason(refund.getReason());
                row.setDescription(refund.getDescription());
                row.setAuditRemark(refund.getAuditRemark());
                row.setAuditTime(refund.getAuditTime());
                row.setRefundTime(refund.getRefundTime());
                row.setCreateTime(refund.getCreateTime());
                if (order != null) {
                    row.setOrderNo(order.getOrderNo());
                    row.setOrderStatus(order.getOrderStatus());
                    row.setPayStatus(order.getPayStatus());
                    row.setTotalQuantity(order.getTotalQuantity());
                    OrderBatchInfoRow batchInfo = batchMap.get(order.getId());
                    row.setWaitReason(RefundRuleSupport.resolveWaitReason(refund.getStatus(),
                            order.getOrderStatus(), order.getPayStatus(),
                            batchInfo == null ? null : batchInfo.getBatchStatus()));
                }
                row.setItems(itemMap.getOrDefault(refund.getOrderId(), new ArrayList<>()));
                rows.add(row);
            }
        }
        RefundPageVo vo = new RefundPageVo();
        vo.setList(rows);
        vo.setTotal(total);
        vo.setPageNum(pageNum);
        vo.setPageSize(pageSize);
        vo.setHasMore((long) pageNum * pageSize < total);
        return vo;
    }

    @Override
    public RefundDetailVo selectMyRefundDetail(Long userId, Long refundId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (refundId == null) {
            throw new BusinessException("退款记录ID不能为空");
        }
        DdRefund refund = ddRefundMapper.selectById(refundId);
        if (refund == null || !Objects.equals(refund.getUserId(), userId)) {
            throw new BusinessException("退款记录不存在或无权查看");
        }
        DdOrder order = refund.getOrderId() == null ? null : ddOrderMapper.selectById(refund.getOrderId());
        RefundDetailVo vo = new RefundDetailVo();
        vo.setRefundId(refund.getId());
        vo.setRefundNo(refund.getRefundNo());
        vo.setOrderId(refund.getOrderId());
        vo.setRefundAmountCent(refund.getRefundAmountCent());
        vo.setReason(refund.getReason());
        vo.setDescription(refund.getDescription());
        vo.setImageUrls(parseProofPaths(refund.getImageUrls()));
        vo.setStatus(refund.getStatus());
        vo.setAuditTime(refund.getAuditTime());
        vo.setAuditRemark(refund.getAuditRemark());
        vo.setRefundTime(refund.getRefundTime());
        vo.setCreateTime(refund.getCreateTime());
        vo.setCanReapply(Boolean.FALSE);
        if (order != null) {
            vo.setOrderNo(order.getOrderNo());
            vo.setOrderStatus(order.getOrderStatus());
            vo.setPayStatus(order.getPayStatus());
            vo.setOrderPaidAmountCent(order.getPaidAmountCent());
            vo.setOrderRefundAmountCent(order.getRefundAmountCent());
            vo.setPickupPointName(order.getPickupPointName());
            vo.setPickupDate(formatPickupDate(order.getPickupDate()));
            vo.setTotalQuantity(order.getTotalQuantity());
            OrderBatchInfoRow batchInfo = loadBatchInfoMap(Collections.singletonList(order.getId())).get(order.getId());
            vo.setWaitReason(RefundRuleSupport.resolveWaitReason(refund.getStatus(), order.getOrderStatus(),
                    order.getPayStatus(), batchInfo == null ? null : batchInfo.getBatchStatus()));
            long paid = safeAmount(order.getPaidAmountCent());
            long refunded = safeAmount(order.getRefundAmountCent());
            boolean hasActive = ddRefundMapper.selectActiveByOrderId(order.getId()) != null;
            String reapplyBlock = RefundRuleSupport.resolveApplyBlockReason(order.getOrderStatus(),
                    order.getPayStatus(), Math.max(0L, paid - refunded), hasActive);
            vo.setCanReapply(RefundConstants.isRejected(refund.getStatus()) && reapplyBlock == null);
            vo.setItems(loadOrderItemVos(order.getId()));
        }
        return vo;
    }

    // ==================== 内部方法 ====================

    private DdRefund insertRefundWithUniqueNo(Long orderId, Long userId, long refundAmountCent, String reason,
                                              String description, String imageUrlsJson, Date now) {
        for (int attempt = 0; attempt < MAX_REFUND_NO_ATTEMPTS; attempt++) {
            DdRefund candidate = new DdRefund();
            candidate.setRefundNo(generateRefundNo());
            candidate.setOrderId(orderId);
            candidate.setUserId(userId);
            candidate.setRefundAmountCent(refundAmountCent);
            candidate.setReason(reason);
            candidate.setDescription(description);
            candidate.setImageUrls(imageUrlsJson);
            candidate.setStatus(RefundConstants.STATUS_PENDING_AUDIT);
            candidate.setCreateBy(userId);
            candidate.setUpdateBy(userId);
            candidate.setCreateTime(now);
            candidate.setUpdateTime(now);
            candidate.setIsDelete(0);
            try {
                int rows = ddRefundMapper.insert(candidate);
                if (rows <= 0 || candidate.getId() == null) {
                    throw new BusinessException("退款申请提交失败，请重试");
                }
                return candidate;
            } catch (DuplicateKeyException e) {
                log.warn("退款单号冲突，重试生成, attempt={}, errorType={}", attempt + 1, e.getClass().getSimpleName());
            }
        }
        throw new BusinessException("退款单号生成冲突，请重试");
    }

    private String generateRefundNo() {
        return "RF" + LocalDateTime.now(OrderConstants.CHINA_ZONE).format(REFUND_NO_TIME_FORMATTER)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    private List<String> normalizeProofPaths(List<String> imageUrls) {
        List<String> paths = new ArrayList<>();
        if (imageUrls == null) {
            return paths;
        }
        for (String path : imageUrls) {
            if (path == null) {
                throw new BusinessException("退款凭证图片路径不合法");
            }
            String trimmed = path.trim();
            if (!StringUtils.hasText(trimmed)) {
                continue;
            }
            if (paths.contains(trimmed)) {
                throw new BusinessException("退款凭证图片不能重复上传");
            }
            paths.add(trimmed);
        }
        return paths;
    }

    private String serializeProofPaths(List<String> paths) {
        if (paths == null || paths.isEmpty()) {
            return null;
        }
        try {
            return JSON_MAPPER.writeValueAsString(paths);
        } catch (Exception e) {
            throw new BusinessException("退款凭证图片数据处理失败，请重试");
        }
    }

    private List<String> parseProofPaths(String json) {
        if (!StringUtils.hasText(json)) {
            return new ArrayList<>();
        }
        try {
            List<String> list = JSON_MAPPER.readValue(json, new TypeReference<List<String>>() {
            });
            return list == null ? new ArrayList<>() : list;
        } catch (Exception e) {
            log.warn("解析退款凭证图片列表失败", e);
            return new ArrayList<>();
        }
    }

    private Map<Long, DdOrder> loadOrderMap(List<Long> orderIds) {
        Map<Long, DdOrder> map = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        List<DdOrder> orders = ddOrderMapper.selectBatchIds(orderIds);
        if (orders != null) {
            for (DdOrder order : orders) {
                map.put(order.getId(), order);
            }
        }
        return map;
    }

    private Map<Long, List<OrderItemVo>> loadOrderItemMap(List<Long> orderIds) {
        Map<Long, List<OrderItemVo>> map = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .in(DdOrderItem::getOrderId, orderIds)
                .orderByAsc(DdOrderItem::getId));
        if (items != null) {
            for (DdOrderItem item : items) {
                map.computeIfAbsent(item.getOrderId(), k -> new ArrayList<>()).add(toItemVo(item));
            }
        }
        return map;
    }

    private Map<Long, OrderBatchInfoRow> loadBatchInfoMap(List<Long> orderIds) {
        Map<Long, OrderBatchInfoRow> map = new HashMap<>();
        if (orderIds == null || orderIds.isEmpty()) {
            return map;
        }
        List<OrderBatchInfoRow> rows = ddDeliveryBatchOrderMapper.selectOrderBatchInfos(orderIds);
        if (rows != null) {
            for (OrderBatchInfoRow row : rows) {
                if (row.getOrderId() != null) {
                    map.put(row.getOrderId(), row);
                }
            }
        }
        return map;
    }

    private List<OrderItemVo> loadOrderItemVos(Long orderId) {
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, orderId)
                .orderByAsc(DdOrderItem::getId));
        List<OrderItemVo> vos = new ArrayList<>();
        if (items != null) {
            for (DdOrderItem item : items) {
                vos.add(toItemVo(item));
            }
        }
        return vos;
    }

    private OrderItemVo toItemVo(DdOrderItem item) {
        OrderItemVo vo = new OrderItemVo();
        vo.setId(item.getId());
        vo.setSpuId(item.getSpuId());
        vo.setSkuId(item.getSkuId());
        vo.setSpuName(item.getSpuName());
        vo.setSkuName(item.getSkuName());
        vo.setSpecText(item.getSpecText());
        vo.setUnitName(item.getUnitName());
        vo.setImageUrl(item.getImageUrl());
        vo.setUnitPriceCent(item.getUnitPriceCent());
        vo.setQuantity(item.getQuantity());
        vo.setAmountCent(item.getAmountCent());
        return vo;
    }

    private long safeAmount(Long cent) {
        return cent == null ? 0L : cent;
    }

    private String formatPickupDate(Date date) {
        if (date == null) {
            return null;
        }
        LocalDate localDate;
        if (date instanceof java.sql.Date) {
            localDate = ((java.sql.Date) date).toLocalDate();
        } else {
            localDate = date.toInstant().atZone(OrderConstants.CHINA_ZONE).toLocalDate();
        }
        return localDate.format(DATE_FORMATTER);
    }
}
