package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.delivery.DeliveryBatchDetailVo;
import com.ddmc.service.dto.delivery.DeliveryBatchListVo;
import com.ddmc.service.dto.delivery.DeliveryBatchOrderVo;
import com.ddmc.service.dto.delivery.DeliverySkuSummaryVo;
import com.ddmc.service.dto.delivery.LeaderDeliveryBatchQuery;
import com.ddmc.service.dto.delivery.LeaderOrderDetailVo;
import com.ddmc.service.dto.delivery.LeaderOrderListQuery;
import com.ddmc.service.dto.delivery.LeaderOrderListVo;
import com.ddmc.service.dto.order.OrderDetailVo;
import com.ddmc.service.dto.refund.OrderBatchInfoRow;
import com.ddmc.service.dto.order.OrderItemVo;
import com.ddmc.service.mapper.DdDeliveryBatchMapper;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.mapper.DdPickupVerifyLogMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.DdDeliveryBatch;
import com.ddmc.service.model.DdDeliveryBatchOrder;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.model.DdPickupVerifyLog;
import com.ddmc.service.model.DdRefund;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserSensitiveInfo;
import com.ddmc.service.service.ILeaderDeliveryService;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.support.OrderConstants;
import com.ddmc.service.support.PickupCodeSupport;
import com.ddmc.service.support.RefundConstants;
import com.ddmc.service.support.RefundRuleSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 团长端配送收货与自提订单服务实现（L03 / L04）
 *
 * <p>团长身份统一由当前登录后台账号（sys_user.user_id）解析真实 dd_leader，
 * 禁止客户端指定团长ID；所有批次与订单数据按所属自提点隔离。</p>
 *
 * <p>确认收货事务：锁顺序 dd_delivery_batch（FOR UPDATE）-> dd_order（按ID升序 FOR UPDATE）；
 * 批次 1配送中->2已收货，关联订单 2配送中->3待自提，同时为关联订单生成唯一提货码、
 * 保存批次收货时间/收货团长及订单收货时间；不增减平台可售库存；重复确认幂等。</p>
 */
@Service
@Slf4j
public class LeaderDeliveryServiceImpl implements ILeaderDeliveryService {

    /** 提货码生成最大尝试次数（唯一索引碰撞重试） */
    private static final int MAX_PICKUP_CODE_ATTEMPTS = 10;
    /** 订单状态：待自提 */
    private static final int ORDER_STATUS_PENDING_PICKUP = OrderConstants.ORDER_STATUS_PENDING_PICKUP;
    /** 订单状态：已完成 */
    private static final int ORDER_STATUS_COMPLETED = OrderConstants.ORDER_STATUS_COMPLETED;
    private static final DateTimeFormatter DATE_FORMATTER = OrderConstants.DATE_FORMATTER;

    @Resource
    private ILeaderManageService leaderManageService;
    @Resource
    private DdDeliveryBatchMapper ddDeliveryBatchMapper;
    @Resource
    private DdDeliveryBatchOrderMapper ddDeliveryBatchOrderMapper;
    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private DdPickupVerifyLogMapper ddPickupVerifyLogMapper;
    @Resource
    private DdRefundMapper ddRefundMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private UserSensitiveInfoMapper userSensitiveInfoMapper;

    // ==================== L03 配送批次列表/详情 ====================

    @Override
    public List<DeliveryBatchListVo> selectLeaderBatchList(Long leaderId, LeaderDeliveryBatchQuery query) {
        if (leaderId == null) {
            throw new BusinessException("未获取到团长信息");
        }
        LeaderDeliveryBatchQuery condition = normalizeBatchQuery(query);
        List<DeliveryBatchListVo> list = ddDeliveryBatchMapper.selectLeaderBatchList(leaderId, condition);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public DeliveryBatchDetailVo selectLeaderBatchDetail(Long sysUserId, Long batchId) {
        if (batchId == null) {
            throw new BusinessException("配送批次ID不能为空");
        }
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        DeliveryBatchDetailVo detail = ddDeliveryBatchMapper.selectLeaderBatchDetail(batchId, leader.getId());
        if (detail == null) {
            throw new BusinessException("配送批次不存在或无权查看");
        }
        fillBatchDetail(detail);
        return detail;
    }

    // ==================== L03 确认收货 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean receiveBatch(Long sysUserId, Long batchId) {
        if (batchId == null) {
            throw new BusinessException("配送批次ID不能为空");
        }
        // 服务端通过当前登录后台账号解析真实团长，不信任客户端指定的团长身份
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);

        // 锁顺序：dd_delivery_batch -> dd_order（按ID升序）
        DdDeliveryBatch batch = ddDeliveryBatchMapper.lockBatchById(batchId);
        if (batch == null) {
            throw new BusinessException("配送批次不存在或已删除");
        }
        DdPickupPoint point = ddPickupPointMapper.selectById(batch.getPickupPointId());
        if (point == null || !Objects.equals(point.getLeaderId(), leader.getId())) {
            throw new BusinessException("配送批次不存在或无权操作");
        }
        // 重复确认收货幂等：已收货批次直接返回成功，不覆盖原收货记录、不重新生成提货码
        if (Objects.equals(batch.getStatus(), OrderConstants.BATCH_STATUS_RECEIVED)) {
            return true;
        }
        if (!Objects.equals(batch.getStatus(), OrderConstants.BATCH_STATUS_DELIVERING)) {
            throw new BusinessException("仅配送中的配送批次可确认收货");
        }

        // 校验批次内全部订单均为配送中且已支付，并校验关联关系/所属自提点/提货日期
        List<DdOrder> orders = lockAndVerifyBatchOrders(batch);
        Date now = new Date();

        // 为尚无提货码的关联订单生成安全随机提货码（唯一索引兜底碰撞重试；已有提货码不覆盖）
        for (DdOrder order : orders) {
            if (StringUtils.hasText(order.getPickupCode())) {
                continue;
            }
            String pickupCode = assignUniquePickupCode(order, sysUserId, now);
            order.setPickupCode(pickupCode);
        }

        // 条件更新批次：仅 1配送中 允许确认收货，校验实际更新行数
        int batchRows = ddDeliveryBatchMapper.update(null, Wrappers.<DdDeliveryBatch>lambdaUpdate()
                .eq(DdDeliveryBatch::getId, batchId)
                .eq(DdDeliveryBatch::getStatus, OrderConstants.BATCH_STATUS_DELIVERING)
                .set(DdDeliveryBatch::getStatus, OrderConstants.BATCH_STATUS_RECEIVED)
                .set(DdDeliveryBatch::getReceiveTime, now)
                .set(DdDeliveryBatch::getReceiveLeaderId, leader.getId())
                .set(DdDeliveryBatch::getUpdateBy, sysUserId)
                .set(DdDeliveryBatch::getUpdateTime, now));
        if (batchRows != 1) {
            throw new BusinessException("配送批次状态已变更，确认收货失败，请刷新后重试");
        }

        // 关联订单统一 配送中(2) -> 待自提(3)，保存收货时间，校验更新记录数量，任一不符合整体回滚
        List<Long> orderIds = new ArrayList<>();
        for (DdOrder order : orders) {
            orderIds.add(order.getId());
        }
        int orderRows = ddOrderMapper.update(null, Wrappers.<DdOrder>lambdaUpdate()
                .in(DdOrder::getId, orderIds)
                .eq(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_DELIVERING)
                .eq(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_PAID)
                .set(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_PENDING_PICKUP)
                .set(DdOrder::getReceiveTime, now)
                .set(DdOrder::getUpdateBy, sysUserId)
                .set(DdOrder::getUpdateTime, now));
        if (orderRows != orderIds.size()) {
            throw new BusinessException("部分订单状态已变更，确认收货失败，请刷新后重试");
        }
        log.info("团长确认收货, batchId={}, batchNo={}, leaderId={}, orderCount={}",
                batchId, batch.getBatchNo(), leader.getId(), orderIds.size());
        return true;
    }

    // ==================== L04 自提订单管理 ====================

    @Override
    public List<LeaderOrderListVo> selectLeaderOrders(Long leaderId, LeaderOrderListQuery query) {
        if (leaderId == null) {
            throw new BusinessException("未获取到团长信息");
        }
        LeaderOrderListQuery condition = normalizeOrderQuery(query);
        // 说明：列表SQL已通过 JOIN dd_pickup_point(leader_id = 当前团长) 强制归属隔离，
        // 传入其他团长的自提点ID不会查出任何数据；此处不额外执行SQL，避免影响 startPage 分页作用对象
        List<LeaderOrderListVo> list = ddOrderMapper.selectLeaderOrderList(leaderId, condition);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public LeaderOrderDetailVo selectLeaderOrderDetail(Long sysUserId, Long orderId) {
        if (orderId == null) {
            throw new BusinessException("订单ID不能为空");
        }
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        DdOrder order = ddOrderMapper.selectLeaderOrder(orderId, leader.getId());
        if (order == null) {
            throw new BusinessException("订单不存在或无权查看");
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, order.getId())
                .orderByAsc(DdOrderItem::getId));
        LeaderOrderDetailVo vo = new LeaderOrderDetailVo();
        vo.setOrder(buildOrderDetail(order, items == null ? new ArrayList<>() : items));
        User user = order.getUserId() == null ? null : userMapper.selectById(order.getUserId());
        if (user != null) {
            vo.setConsumerNickname(user.getNickname());
            vo.setConsumerAvatar(user.getAvatar());
        } else {
            vo.setConsumerNickname("用户已删除");
        }
        UserSensitiveInfo sensitiveInfo = order.getUserId() == null ? null
                : userSensitiveInfoMapper.selectOne(new LambdaQueryWrapper<UserSensitiveInfo>()
                .eq(UserSensitiveInfo::getUserId, order.getUserId())
                .last("limit 1"));
        if (sensitiveInfo != null) {
            vo.setConsumerPhone(maskPhone(sensitiveInfo.getPhone()));
        }
        return vo;
    }

    // ==================== 内部方法 ====================

    private LeaderDeliveryBatchQuery normalizeBatchQuery(LeaderDeliveryBatchQuery query) {
        LeaderDeliveryBatchQuery condition = query == null ? new LeaderDeliveryBatchQuery() : query;
        condition.setPickupDate(normalizeOptionalDate(condition.getPickupDate(), "提货日期"));
        Integer status = condition.getStatus();
        if (status != null && status != OrderConstants.BATCH_STATUS_PENDING
                && status != OrderConstants.BATCH_STATUS_DELIVERING
                && status != OrderConstants.BATCH_STATUS_RECEIVED) {
            throw new BusinessException("配送状态筛选不合法");
        }
        return condition;
    }

    private LeaderOrderListQuery normalizeOrderQuery(LeaderOrderListQuery query) {
        LeaderOrderListQuery condition = query == null ? new LeaderOrderListQuery() : query;
        String orderNo = condition.getOrderNo() == null ? null : condition.getOrderNo().trim();
        condition.setOrderNo(StringUtils.hasText(orderNo) ? orderNo : null);
        condition.setPickupDate(normalizeOptionalDate(condition.getPickupDate(), "提货日期"));
        Integer status = condition.getOrderStatus();
        if (status != null && status != ORDER_STATUS_PENDING_PICKUP && status != ORDER_STATUS_COMPLETED) {
            throw new BusinessException("订单状态筛选不合法，仅支持待自提或已完成");
        }
        return condition;
    }

    /**
     * 锁定批次关联订单并校验：关系存在、订单属于同一自提点/提货日期、已支付且处于配送中
     */
    private List<DdOrder> lockAndVerifyBatchOrders(DdDeliveryBatch batch) {
        List<DdDeliveryBatchOrder> relations = ddDeliveryBatchOrderMapper.selectByBatchId(batch.getId());
        if (relations == null || relations.isEmpty()) {
            throw new BusinessException("配送批次中没有关联订单，无法确认收货");
        }
        List<Long> orderIds = new ArrayList<>();
        for (DdDeliveryBatchOrder relation : relations) {
            if (relation.getOrderId() != null && !orderIds.contains(relation.getOrderId())) {
                orderIds.add(relation.getOrderId());
            }
        }
        if (orderIds.isEmpty()) {
            throw new BusinessException("配送批次中没有关联订单，无法确认收货");
        }
        orderIds.sort(Long::compareTo);
        List<DdOrder> lockedOrders = ddOrderMapper.lockByIds(orderIds);
        if (lockedOrders == null || lockedOrders.size() != orderIds.size()) {
            throw new BusinessException("批次关联订单数据异常，请刷新后重试");
        }
        Map<Long, DdOrder> orderMap = new HashMap<>();
        for (DdOrder order : lockedOrders) {
            orderMap.put(order.getId(), order);
        }
        String batchDate = formatPickupDate(batch.getPickupDate());
        List<DdOrder> ordered = new ArrayList<>();
        for (Long orderId : orderIds) {
            DdOrder order = orderMap.get(orderId);
            if (order == null) {
                throw new BusinessException("批次关联订单数据异常，请刷新后重试");
            }
            if (!Objects.equals(order.getPickupPointId(), batch.getPickupPointId())) {
                throw new BusinessException("订单" + order.getOrderNo() + "与批次自提点不一致，请刷新后重试");
            }
            if (!Objects.equals(batchDate, formatPickupDate(order.getPickupDate()))) {
                throw new BusinessException("订单" + order.getOrderNo() + "与批次提货日期不一致，请刷新后重试");
            }
            if (!OrderConstants.canReceiveOrder(order.getOrderStatus(), order.getPayStatus())) {
                throw new BusinessException("订单" + order.getOrderNo() + "当前不是配送中状态，确认收货失败");
            }
            ordered.add(order);
        }
        return ordered;
    }

    /**
     * 为订单分配唯一提货码：SecureRandom 生成 + 预查重 + 唯一索引冲突重试
     */
    private String assignUniquePickupCode(DdOrder order, Long operatorId, Date now) {
        for (int attempt = 0; attempt < MAX_PICKUP_CODE_ATTEMPTS; attempt++) {
            String pickupCode = PickupCodeSupport.generate();
            if (ddOrderMapper.countByPickupCode(pickupCode, order.getId()) > 0) {
                continue;
            }
            try {
                int rows = ddOrderMapper.assignPickupCode(order.getId(), pickupCode, operatorId, now);
                if (rows != 1) {
                    throw new BusinessException("订单" + order.getOrderNo() + "提货码分配失败，请重试");
                }
                return pickupCode;
            } catch (DuplicateKeyException e) {
                // 仅记录异常类型与订单ID，禁止输出异常消息（可能包含完整提货码）
                log.warn("提货码唯一索引冲突，重试生成, orderId={}, attempt={}, errorType={}",
                        order.getId(), attempt + 1, e.getClass().getSimpleName());
            }
        }
        throw new BusinessException("提货码生成冲突，请稍后重试");
    }

    /**
     * 填充批次详情清单（商品汇总、订单清单、数量统计）
     */
    private void fillBatchDetail(DeliveryBatchDetailVo detail) {
        List<DeliverySkuSummaryVo> skus = ddDeliveryBatchMapper.selectBatchSkuSummary(detail.getBatchId());
        List<DeliveryBatchOrderVo> orders = ddDeliveryBatchMapper.selectBatchOrders(detail.getBatchId());
        List<DeliveryBatchOrderVo> orderList = orders == null ? new ArrayList<>() : orders;
        int totalQuantity = 0;
        for (DeliveryBatchOrderVo order : orderList) {
            totalQuantity += order.getTotalQuantity() == null ? 0 : order.getTotalQuantity();
        }
        detail.setSkuList(skus == null ? new ArrayList<>() : skus);
        detail.setOrders(orderList);
        detail.setOrderCount(orderList.size());
        detail.setTotalQuantity(totalQuantity);
    }

    private OrderDetailVo buildOrderDetail(DdOrder order, List<DdOrderItem> items) {
        OrderDetailVo vo = new OrderDetailVo();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setUserId(order.getUserId());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setPayStatus(order.getPayStatus());
        vo.setTotalQuantity(order.getTotalQuantity());
        vo.setTotalAmountCent(order.getTotalAmountCent());
        vo.setPaidAmountCent(order.getPaidAmountCent());
        vo.setRefundAmountCent(order.getRefundAmountCent());
        vo.setPickupPointId(order.getPickupPointId());
        vo.setPickupPointName(order.getPickupPointName());
        vo.setPickupPointAddress(order.getPickupPointAddress());
        vo.setPickupContactName(order.getPickupContactName());
        vo.setPickupContactPhone(order.getPickupContactPhone());
        vo.setPickupDate(formatPickupDate(order.getPickupDate()));
        // 团长端普通查询不返回完整提货码（消费者核销凭证）；核销结果与时间来源于真实核销记录，不根据订单状态推断
        vo.setPickupCode(null);
        DdPickupVerifyLog verifyLog = ddPickupVerifyLogMapper.selectOne(Wrappers.<DdPickupVerifyLog>lambdaQuery()
                .eq(DdPickupVerifyLog::getOrderId, order.getId())
                .last("limit 1"));
        vo.setVerified(verifyLog != null);
        vo.setVerifyTime(verifyLog == null ? null : verifyLog.getVerifyTime());
        // 关联最新售后状态（团长订单详情展示关联售后进度）
        DdRefund latestRefund = ddRefundMapper.selectLatestByOrderId(order.getId());
        if (latestRefund != null) {
            vo.setRefundId(latestRefund.getId());
            vo.setRefundNo(latestRefund.getRefundNo());
            vo.setRefundStatus(latestRefund.getStatus());
            if (RefundConstants.isApproved(latestRefund.getStatus())) {
                OrderBatchInfoRow batchInfo = loadOrderBatchInfo(order.getId());
                vo.setRefundWaitReason(RefundRuleSupport.resolveWaitReason(latestRefund.getStatus(),
                        order.getOrderStatus(), order.getPayStatus(), batchInfo == null ? null : batchInfo.getBatchStatus()));
            }
        }
        vo.setRemark(order.getRemark());
        vo.setCancelReason(order.getCancelReason());
        vo.setPayTime(order.getPayTime());
        vo.setDeliveryTime(order.getDeliveryTime());
        vo.setReceiveTime(order.getReceiveTime());
        vo.setFinishTime(order.getFinishTime());
        vo.setCancelTime(order.getCancelTime());
        vo.setCreateTime(order.getCreateTime());
        vo.setUpdateTime(order.getUpdateTime());
        List<OrderItemVo> itemVos = new ArrayList<>();
        for (DdOrderItem item : items) {
            OrderItemVo itemVo = new OrderItemVo();
            itemVo.setId(item.getId());
            itemVo.setSpuId(item.getSpuId());
            itemVo.setSkuId(item.getSkuId());
            itemVo.setSpuName(item.getSpuName());
            itemVo.setSkuName(item.getSkuName());
            itemVo.setSpecText(item.getSpecText());
            itemVo.setUnitName(item.getUnitName());
            itemVo.setImageUrl(item.getImageUrl());
            itemVo.setUnitPriceCent(item.getUnitPriceCent());
            itemVo.setQuantity(item.getQuantity());
            itemVo.setAmountCent(item.getAmountCent());
            itemVos.add(itemVo);
        }
        vo.setItems(itemVos);
        return vo;
    }

    private String normalizeOptionalDate(String value, String fieldLabel) {
        String text = value == null ? null : value.trim();
        if (!StringUtils.hasText(text)) {
            return null;
        }
        if (!text.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
            throw new BusinessException(fieldLabel + "格式不正确，应为yyyy-MM-dd");
        }
        try {
            LocalDate.parse(text, DATE_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new BusinessException(fieldLabel + "不是有效日期");
        }
        return text;
    }

    private OrderBatchInfoRow loadOrderBatchInfo(Long orderId) {
        if (orderId == null) {
            return null;
        }
        List<OrderBatchInfoRow> rows = ddDeliveryBatchOrderMapper.selectOrderBatchInfos(Collections.singletonList(orderId));
        return rows == null || rows.isEmpty() ? null : rows.get(0);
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

    /**
     * 手机号脱敏：保留前3位与后4位
     */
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
}
