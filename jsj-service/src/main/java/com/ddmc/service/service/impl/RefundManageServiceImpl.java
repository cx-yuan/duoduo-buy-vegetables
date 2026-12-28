package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.order.OrderItemVo;
import com.ddmc.service.dto.refund.AdminRefundAuditCommand;
import com.ddmc.service.dto.refund.AdminRefundAuditResultVo;
import com.ddmc.service.dto.refund.AdminRefundDetailVo;
import com.ddmc.service.dto.refund.AdminRefundExecuteResultVo;
import com.ddmc.service.dto.refund.AdminRefundListVo;
import com.ddmc.service.dto.refund.AdminRefundQuery;
import com.ddmc.service.dto.refund.OrderBatchInfoRow;
import com.ddmc.service.dto.refund.RefundProofFileVo;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdProductStockLogMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdRefund;
import com.ddmc.service.service.IDdStockService;
import com.ddmc.service.service.IRefundManageService;
import com.ddmc.service.support.OrderConstants;
import com.ddmc.service.support.RefundConstants;
import com.ddmc.service.support.RefundProofStorage;
import com.ddmc.service.support.RefundRuleSupport;
import com.ddmc.service.support.StockReturnLockSupport;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 后台售后退款管理服务实现（A14）
 *
 * <p>锁顺序约定：统一「先订单行锁 -> 后退款记录行锁 -> 库存相关 SPU/SKU/库存行锁」，与下单/取消/配送/核销兼容。</p>
 * <p>模拟退款库存策略：仅「待配送且尚未分配配送批次」的订单返还真实库存（类型6退款返还流水，操作人类型为后台用户）；
 * 已分配批次但未确认收货的退款暂不执行；已收货/待自提/已完成订单退款不自动增加可售库存。</p>
 */
@Service
@Slf4j
public class RefundManageServiceImpl implements IRefundManageService {

    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    @Resource
    private DdRefundMapper ddRefundMapper;
    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private DdDeliveryBatchOrderMapper ddDeliveryBatchOrderMapper;
    @Resource
    private IDdStockService ddStockService;
    @Resource
    private DdProductStockLogMapper ddProductStockLogMapper;
    @Resource
    private RefundProofStorage refundProofStorage;
    @Resource
    private StockReturnLockSupport stockReturnLockSupport;

    // ==================== 列表与详情 ====================

    @Override
    public List<AdminRefundListVo> selectRefundList(AdminRefundQuery query) {
        AdminRefundQuery condition = normalizeQuery(query);
        List<AdminRefundListVo> list = ddRefundMapper.selectAdminRefundList(condition);
        if (list == null) {
            return new ArrayList<>();
        }
        if (list.isEmpty()) {
            // 保留 PageHelper 原始分页对象（Page 为 List 子类，携带 total），避免空页丢失总记录数
            return list;
        }
        List<Long> orderIds = new ArrayList<>();
        for (AdminRefundListVo vo : list) {
            if (vo.getOrderId() != null && !orderIds.contains(vo.getOrderId())) {
                orderIds.add(vo.getOrderId());
            }
        }
        Map<Long, OrderBatchInfoRow> batchMap = loadBatchInfoMap(orderIds);
        for (AdminRefundListVo vo : list) {
            OrderBatchInfoRow batchInfo = batchMap.get(vo.getOrderId());
            vo.setBatchId(batchInfo == null ? null : batchInfo.getBatchId());
            vo.setBatchStatus(batchInfo == null ? null : batchInfo.getBatchStatus());
            vo.setCanExecuteRefund(RefundRuleSupport.canExecuteRefund(vo.getStatus(), vo.getOrderStatus(),
                    vo.getPayStatus(), batchInfo));
            vo.setExecuteBlockReason(RefundRuleSupport.resolveExecuteBlockReason(vo.getStatus(),
                    vo.getOrderStatus(), vo.getPayStatus(), batchInfo));
        }
        return list;
    }

    @Override
    public AdminRefundDetailVo selectRefundDetail(Long refundId) {
        if (refundId == null) {
            throw new BusinessException("退款记录ID不能为空");
        }
        AdminRefundDetailVo detail = ddRefundMapper.selectAdminRefundDetail(refundId);
        if (detail == null) {
            throw new BusinessException("退款记录不存在");
        }
        detail.setImageUrls(parseProofPaths(detail.getImageUrlsText()));
        detail.setConsumerPhone(maskPhone(detail.getConsumerPhone()));
        detail.setItems(loadOrderItemVos(detail.getOrderId()));
        OrderBatchInfoRow batchInfo = loadBatchInfoMap(Collections.singletonList(detail.getOrderId()))
                .get(detail.getOrderId());
        if (batchInfo != null) {
            detail.setBatchId(batchInfo.getBatchId());
            detail.setBatchNo(batchInfo.getBatchNo());
            detail.setBatchStatus(batchInfo.getBatchStatus());
            detail.setBatchDispatchTime(batchInfo.getDispatchTime());
            detail.setBatchReceiveTime(batchInfo.getReceiveTime());
        }
        detail.setCanExecuteRefund(RefundRuleSupport.canExecuteRefund(detail.getStatus(), detail.getOrderStatus(),
                detail.getPayStatus(), batchInfo));
        detail.setExecuteBlockReason(RefundRuleSupport.resolveExecuteBlockReason(detail.getStatus(),
                detail.getOrderStatus(), detail.getPayStatus(), batchInfo));
        return detail;
    }

    @Override
    public RefundProofFileVo loadRefundProof(Long refundId, String path) {
        if (refundId == null) {
            throw new BusinessException("退款记录ID不能为空");
        }
        DdRefund refund = ddRefundMapper.selectById(refundId);
        if (refund == null) {
            throw new BusinessException("退款记录不存在");
        }
        List<String> proofPaths = parseProofPaths(refund.getImageUrls());
        String targetPath = path == null ? null : path.trim();
        if (targetPath == null || targetPath.isEmpty() || !proofPaths.contains(targetPath)) {
            throw new BusinessException("凭证图片不存在或无权查看");
        }
        // 校验图片归属该退款记录对应消费者（路径前缀必须为 refund-proof/{userId}/）并安全读取
        byte[] content = refundProofStorage.loadProof(targetPath, refund.getUserId());
        RefundProofFileVo vo = new RefundProofFileVo();
        vo.setContent(content);
        vo.setContentType(refundProofStorage.contentType(targetPath));
        return vo;
    }

    // ==================== 审核 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public AdminRefundAuditResultVo auditRefund(AdminRefundAuditCommand command) {
        if (command == null || command.getRefundId() == null) {
            throw new BusinessException("退款记录ID不能为空");
        }
        if (command.getOperatorId() == null) {
            throw new BusinessException("未获取到审核人信息");
        }
        Integer auditResult = command.getAuditResult();
        if (auditResult == null || (auditResult != RefundConstants.AUDIT_RESULT_APPROVE
                && auditResult != RefundConstants.AUDIT_RESULT_REJECT)) {
            throw new BusinessException("审核结果不合法");
        }
        String remark = command.getAuditRemark() == null ? "" : command.getAuditRemark().trim();
        if (auditResult == RefundConstants.AUDIT_RESULT_REJECT && !StringUtils.hasText(remark)) {
            throw new BusinessException("审核拒绝必须填写拒绝原因");
        }
        if (remark.length() > RefundConstants.MAX_AUDIT_REMARK_LENGTH) {
            throw new BusinessException("审核意见长度不能超过" + RefundConstants.MAX_AUDIT_REMARK_LENGTH + "个字符");
        }
        DdRefund snapshot = ddRefundMapper.selectById(command.getRefundId());
        if (snapshot == null) {
            throw new BusinessException("退款申请不存在");
        }
        // 统一锁顺序：先订单行锁 -> 后退款记录行锁
        DdOrder order = snapshot.getOrderId() == null ? null : ddOrderMapper.lockById(snapshot.getOrderId());
        if (order == null) {
            throw new BusinessException("退款申请关联订单不存在");
        }
        DdRefund refund = ddRefundMapper.lockById(command.getRefundId());
        if (refund == null || !Objects.equals(refund.getOrderId(), order.getId())) {
            throw new BusinessException("退款申请不存在");
        }
        if (RefundConstants.isRefunded(refund.getStatus())) {
            throw new BusinessException("该退款申请已完成退款，不可重复审核");
        }
        if (!RefundConstants.isPendingAudit(refund.getStatus())) {
            throw new BusinessException("仅待审核的退款申请可审核");
        }
        if (auditResult == RefundConstants.AUDIT_RESULT_APPROVE) {
            if (!Objects.equals(order.getPayStatus(), OrderConstants.PAY_STATUS_PAID)
                    || order.getOrderStatus() == null
                    || order.getOrderStatus() == OrderConstants.ORDER_STATUS_PENDING_PAY
                    || order.getOrderStatus() == OrderConstants.ORDER_STATUS_CANCELED
                    || order.getOrderStatus() == OrderConstants.ORDER_STATUS_REFUNDED) {
                throw new BusinessException("订单状态已变更，无法审核通过");
            }
        }
        Date now = new Date();
        int newStatus = auditResult == RefundConstants.AUDIT_RESULT_APPROVE
                ? RefundConstants.STATUS_APPROVED : RefundConstants.STATUS_REJECTED;
        int rows = ddRefundMapper.update(null, Wrappers.<DdRefund>lambdaUpdate()
                .eq(DdRefund::getId, refund.getId())
                .eq(DdRefund::getStatus, RefundConstants.STATUS_PENDING_AUDIT)
                .set(DdRefund::getStatus, newStatus)
                .set(DdRefund::getAuditBy, command.getOperatorId())
                .set(DdRefund::getAuditTime, now)
                .set(DdRefund::getAuditRemark, StringUtils.hasText(remark) ? remark : null)
                .set(DdRefund::getUpdateBy, command.getOperatorId())
                .set(DdRefund::getUpdateTime, now));
        if (rows != 1) {
            throw new BusinessException("退款申请状态已变更，请刷新后重试");
        }
        log.info("售后退款审核完成, refundId={}, refundNo={}, auditResult={}, operatorId={}",
                refund.getId(), refund.getRefundNo(), auditResult, command.getOperatorId());
        AdminRefundAuditResultVo result = new AdminRefundAuditResultVo();
        result.setRefundId(refund.getId());
        result.setRefundNo(refund.getRefundNo());
        result.setStatus(newStatus);
        result.setAuditTime(now);
        result.setAuditRemark(StringUtils.hasText(remark) ? remark : null);
        return result;
    }

    // ==================== 模拟退款 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public AdminRefundExecuteResultVo executeRefund(Long refundId, Long operatorId) {
        if (refundId == null) {
            throw new BusinessException("退款记录ID不能为空");
        }
        if (operatorId == null) {
            throw new BusinessException("未获取到操作人信息");
        }
        DdRefund snapshot = ddRefundMapper.selectById(refundId);
        if (snapshot == null) {
            throw new BusinessException("退款申请不存在");
        }
        // 统一锁顺序：先订单行锁 -> 后退款记录行锁 -> 库存 SPU/SKU/库存行锁
        DdOrder order = snapshot.getOrderId() == null ? null : ddOrderMapper.lockById(snapshot.getOrderId());
        if (order == null) {
            throw new BusinessException("退款申请关联订单不存在");
        }
        DdRefund refund = ddRefundMapper.lockById(refundId);
        if (refund == null || !Objects.equals(refund.getOrderId(), order.getId())) {
            throw new BusinessException("退款申请不存在");
        }
        // 已成功退款的重复请求幂等返回原退款结果，不重复增加退款金额、不重复生成库存流水；
        // 库存返还情况根据真实历史库存流水（类型6退款返还 + 退款单号）判定，不固定返回false
        if (RefundConstants.isRefunded(refund.getStatus())) {
            boolean stockReturned = ddProductStockLogMapper.countRefundReturnLog(order.getId(), refund.getRefundNo()) > 0;
            return buildExecuteResult(refund, order, stockReturned, true, "该退款申请已完成退款，请勿重复操作");
        }
        if (!RefundConstants.isApproved(refund.getStatus())) {
            throw new BusinessException("仅审核通过的退款申请可执行退款");
        }
        if (!Objects.equals(order.getPayStatus(), OrderConstants.PAY_STATUS_PAID)) {
            throw new BusinessException("订单支付状态已变更，不可执行退款");
        }
        long paid = safeAmount(order.getPaidAmountCent());
        long refunded = safeAmount(order.getRefundAmountCent());
        long refundAmount = safeAmount(refund.getRefundAmountCent());
        long refundable = paid - refunded;
        if (refundAmount <= 0 || refundable <= 0 || refundAmount > refundable) {
            throw new BusinessException("退款金额与订单可退金额不一致，请刷新后重试");
        }
        if (refundAmount != refundable) {
            throw new BusinessException("本阶段仅支持整单全额退款，退款金额与订单可退金额不一致");
        }
        // 批次信息：selectOrderBatchInfos 采用 LEFT JOIN，batchInfo==null 表示确实未分配批次，
        // batchInfo 存在但 batchStatus 为空表示存在关联记录但批次缺失/已删除（关联数据异常）
        OrderBatchInfoRow batchInfo = loadBatchInfoMap(Collections.singletonList(order.getId())).get(order.getId());
        if (RefundRuleSupport.isBatchRelationAnomaly(batchInfo)) {
            throw new BusinessException(RefundRuleSupport.BATCH_RELATION_ANOMALY_MSG);
        }
        String blockReason = RefundRuleSupport.resolveExecuteBlockReason(refund.getStatus(), order.getOrderStatus(),
                order.getPayStatus(), batchInfo);
        if (blockReason != null) {
            throw new BusinessException(blockReason);
        }
        boolean stockReturn = RefundRuleSupport.shouldReturnStock(order.getOrderStatus(), batchInfo);
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, order.getId())
                .orderByAsc(DdOrderItem::getId));
        if (stockReturn && (items == null || items.isEmpty())) {
            throw new BusinessException("订单明细不存在，无法执行退款");
        }
        Date now = new Date();
        // 1. 条件更新退款记录 1审核通过 -> 3已退款，校验影响行数
        int refundRows = ddRefundMapper.update(null, Wrappers.<DdRefund>lambdaUpdate()
                .eq(DdRefund::getId, refund.getId())
                .eq(DdRefund::getStatus, RefundConstants.STATUS_APPROVED)
                .set(DdRefund::getStatus, RefundConstants.STATUS_REFUNDED)
                .set(DdRefund::getRefundTime, now)
                .set(DdRefund::getUpdateBy, operatorId)
                .set(DdRefund::getUpdateTime, now));
        if (refundRows != 1) {
            throw new BusinessException("退款记录状态已变更，请刷新后重试");
        }
        // 2. 条件更新订单：状态->6已退款、支付状态->2已退款、累加已退款金额，保留原实付金额与历史业务时间
        long newRefundAmount = refunded + refundAmount;
        if (newRefundAmount > paid) {
            throw new BusinessException("退款金额超出订单实付金额，无法执行退款");
        }
        int orderRows = ddOrderMapper.update(null, Wrappers.<DdOrder>lambdaUpdate()
                .eq(DdOrder::getId, order.getId())
                .eq(DdOrder::getOrderStatus, order.getOrderStatus())
                .eq(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_PAID)
                .set(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_REFUNDED)
                .set(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_REFUNDED)
                .set(DdOrder::getRefundAmountCent, newRefundAmount)
                .set(DdOrder::getUpdateBy, operatorId)
                .set(DdOrder::getUpdateTime, now));
        if (orderRows != 1) {
            throw new BusinessException("订单状态已变更，退款失败，请刷新后重试");
        }
        // 3. 按履约情况处理库存：仅待配送且未分配配送批次时按订单明细返还真实库存（类型6退款返还，后台操作人）
        // 统一锁顺序：订单 -> 退款记录 -> 全部SPU(升序) -> 全部SKU(升序) -> 全部库存记录(升序)，复用取消订单库存返还加锁逻辑
        if (stockReturn) {
            for (DdOrderItem item : items) {
                if (item.getSkuId() == null || item.getQuantity() == null || item.getQuantity() <= 0) {
                    throw new BusinessException("订单明细数据异常，无法返还库存，退款已取消");
                }
            }
            stockReturnLockSupport.lockProductRowsForReturn(items);
            List<DdOrderItem> sortedItems = stockReturnLockSupport.sortItemsForReturn(items);
            String remark = "售后退款返还，退款单号：" + refund.getRefundNo();
            for (DdOrderItem item : sortedItems) {
                ddStockService.applyStockChange(item.getSkuId(), RefundConstants.STOCK_CHANGE_REFUND_RETURN,
                        item.getQuantity(), order.getId(), remark, operatorId, RefundConstants.OPERATOR_TYPE_ADMIN);
            }
        }
        log.info("售后退款执行成功, refundId={}, refundNo={}, orderId={}, operatorId={}, amount={}, stockReturned={}",
                refund.getId(), refund.getRefundNo(), order.getId(), operatorId, refundAmount, stockReturn);
        DdRefund latestRefund = ddRefundMapper.selectById(refund.getId());
        DdOrder latestOrder = ddOrderMapper.selectById(order.getId());
        return buildExecuteResult(latestRefund == null ? refund : latestRefund,
                latestOrder == null ? order : latestOrder, stockReturn, false, "退款成功");
    }

    // ==================== 内部方法 ====================

    private AdminRefundExecuteResultVo buildExecuteResult(DdRefund refund, DdOrder order,
                                                          boolean stockReturned, boolean alreadyRefunded, String message) {
        AdminRefundExecuteResultVo vo = new AdminRefundExecuteResultVo();
        vo.setRefundId(refund.getId());
        vo.setRefundNo(refund.getRefundNo());
        vo.setOrderId(refund.getOrderId());
        vo.setOrderNo(order == null ? null : order.getOrderNo());
        vo.setStatus(refund.getStatus());
        vo.setRefundTime(refund.getRefundTime());
        vo.setOrderStatus(order == null ? null : order.getOrderStatus());
        vo.setPayStatus(order == null ? null : order.getPayStatus());
        vo.setRefundAmountCent(refund.getRefundAmountCent());
        vo.setStockReturned(stockReturned);
        vo.setAlreadyRefunded(alreadyRefunded);
        vo.setMessage(message);
        return vo;
    }

    private AdminRefundQuery normalizeQuery(AdminRefundQuery query) {
        AdminRefundQuery condition = query == null ? new AdminRefundQuery() : query;
        String refundNo = condition.getRefundNo() == null ? null : condition.getRefundNo().trim();
        String orderNo = condition.getOrderNo() == null ? null : condition.getOrderNo().trim();
        condition.setRefundNo(StringUtils.hasText(refundNo) ? refundNo : null);
        condition.setOrderNo(StringUtils.hasText(orderNo) ? orderNo : null);
        if (condition.getStatus() != null && !RefundConstants.isValidStatus(condition.getStatus())) {
            throw new BusinessException("退款状态筛选不合法");
        }
        String beginTime = condition.getBeginTime() == null ? null : condition.getBeginTime().trim();
        String endTime = condition.getEndTime() == null ? null : condition.getEndTime().trim();
        if (StringUtils.hasText(beginTime) && beginTime.length() == 10) {
            beginTime = beginTime + " 00:00:00";
        }
        if (StringUtils.hasText(endTime) && endTime.length() == 10) {
            endTime = endTime + " 23:59:59";
        }
        condition.setBeginTime(StringUtils.hasText(beginTime) ? beginTime : null);
        condition.setEndTime(StringUtils.hasText(endTime) ? endTime : null);
        return condition;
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
        List<OrderItemVo> vos = new ArrayList<>();
        if (orderId == null) {
            return vos;
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, orderId)
                .orderByAsc(DdOrderItem::getId));
        if (items != null) {
            for (DdOrderItem item : items) {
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
                vos.add(vo);
            }
        }
        return vos;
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

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            return null;
        }
        String value = phone.trim();
        if (value.length() < 7) {
            return "***";
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }

    private long safeAmount(Long cent) {
        return cent == null ? 0L : cent;
    }
}
