package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.delivery.DeliveryBatchCreateCommand;
import com.ddmc.service.dto.delivery.DeliveryBatchDetailVo;
import com.ddmc.service.dto.delivery.DeliveryBatchListVo;
import com.ddmc.service.dto.delivery.DeliveryBatchOrderVo;
import com.ddmc.service.dto.delivery.DeliveryBatchQuery;
import com.ddmc.service.dto.delivery.DeliveryPendingGroupDetailVo;
import com.ddmc.service.dto.delivery.DeliveryPendingGroupVo;
import com.ddmc.service.dto.delivery.DeliveryPendingOrderVo;
import com.ddmc.service.dto.delivery.DeliveryPendingQuery;
import com.ddmc.service.dto.delivery.DeliverySkuSummaryVo;
import com.ddmc.service.mapper.DdDeliveryBatchMapper;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.model.DdDeliveryBatch;
import com.ddmc.service.model.DdDeliveryBatchOrder;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.service.IDeliveryManageService;
import com.ddmc.service.support.OrderConstants;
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
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 后台配送管理服务实现（A11）
 *
 * <p>锁顺序约定（与现有订单/自提点操作兼容，避免死锁）：</p>
 * <ul>
 *     <li>创建批次：dd_pickup_point（FOR UPDATE）-> dd_order（按ID升序 FOR UPDATE）</li>
 *     <li>确认发货：dd_delivery_batch（FOR UPDATE）-> dd_order（按ID升序 FOR UPDATE）</li>
 *     <li>团长确认收货：dd_delivery_batch（FOR UPDATE）-> dd_order（按ID升序 FOR UPDATE）</li>
 * </ul>
 * <p>创建批次不修改订单状态，订单仍为待配送(1)；确认发货才将关联订单 1->2；团长收货 2->3。
 * 订单与库存扣减在创建订单阶段已完成，发货/收货均不增减库存。</p>
 */
@Service
@Slf4j
public class DeliveryManageServiceImpl implements IDeliveryManageService {

    /** 单次创建批次最大订单数量 */
    private static final int MAX_BATCH_ORDER_COUNT = 500;
    /** 批次编号生成最大重试次数 */
    private static final int MAX_BATCH_NO_ATTEMPTS = 3;
    /** 日期格式 */
    private static final DateTimeFormatter DATE_FORMATTER = OrderConstants.DATE_FORMATTER;
    /** 批次编号时间部分格式 */
    private static final DateTimeFormatter BATCH_NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    @Resource
    private DdDeliveryBatchMapper ddDeliveryBatchMapper;
    @Resource
    private DdDeliveryBatchOrderMapper ddDeliveryBatchOrderMapper;
    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;
    @Resource
    private DdRefundMapper ddRefundMapper;

    // ==================== 待配送订单汇总 ====================

    @Override
    public List<DeliveryPendingGroupVo> selectPendingGroups(DeliveryPendingQuery query) {
        DeliveryPendingQuery condition = normalizePendingQuery(query);
        List<DeliveryPendingGroupVo> groups = ddDeliveryBatchMapper.selectPendingGroups(condition);
        if (groups == null || groups.isEmpty()) {
            return new ArrayList<>();
        }
        for (DeliveryPendingGroupVo group : groups) {
            if (group.getSkuList() == null) {
                group.setSkuList(new ArrayList<>());
            }
        }
        // 按当前页分组批量查询SKU汇总，避免 N+1
        List<DeliverySkuSummaryVo> skus = ddDeliveryBatchMapper.selectPendingSkuSummaryForGroups(groups);
        Map<String, List<DeliverySkuSummaryVo>> skuMap = new HashMap<>();
        if (skus != null) {
            for (DeliverySkuSummaryVo sku : skus) {
                skuMap.computeIfAbsent(groupKey(sku.getGroupPickupPointId(), sku.getGroupPickupDate()), k -> new ArrayList<>())
                        .add(sku);
            }
        }
        for (DeliveryPendingGroupVo group : groups) {
            List<DeliverySkuSummaryVo> list = skuMap.get(groupKey(group.getPickupPointId(), group.getPickupDate()));
            group.setSkuList(list == null ? new ArrayList<>() : list);
        }
        return groups;
    }

    @Override
    public DeliveryPendingGroupDetailVo selectPendingGroupDetail(Long pickupPointId, String pickupDate) {
        if (pickupPointId == null) {
            throw new BusinessException("自提点ID不能为空");
        }
        String dateText = normalizeDate(pickupDate, "提货日期");
        DdPickupPoint point = ddPickupPointMapper.selectById(pickupPointId);
        if (point == null) {
            throw new BusinessException("自提点不存在或已删除");
        }
        List<DeliveryPendingOrderVo> orders = ddDeliveryBatchMapper.selectPendingGroupOrders(pickupPointId, dateText);
        if (orders == null || orders.isEmpty()) {
            throw new BusinessException("该分组暂无待配送订单，请刷新后重试");
        }
        int totalQuantity = 0;
        for (DeliveryPendingOrderVo order : orders) {
            totalQuantity += order.getTotalQuantity() == null ? 0 : order.getTotalQuantity();
        }
        List<DeliverySkuSummaryVo> skus = ddDeliveryBatchMapper.selectPendingSkuSummaryForGroup(pickupPointId, dateText);
        DeliveryPendingGroupDetailVo vo = new DeliveryPendingGroupDetailVo();
        vo.setPickupPointId(pickupPointId);
        vo.setPickupPointName(point.getPointName());
        vo.setPickupPointAddress(buildFullAddress(point));
        vo.setPickupDate(dateText);
        vo.setOrderCount(orders.size());
        vo.setTotalQuantity(totalQuantity);
        vo.setOrders(orders);
        vo.setSkuList(skus == null ? new ArrayList<>() : skus);
        return vo;
    }

    // ==================== 创建配送批次 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public Long createBatch(DeliveryBatchCreateCommand command) {
        if (command == null) {
            throw new BusinessException("创建批次参数不能为空");
        }
        if (command.getOperatorId() == null) {
            throw new BusinessException("未获取到操作人信息");
        }
        Long pickupPointId = command.getPickupPointId();
        if (pickupPointId == null) {
            throw new BusinessException("自提点不能为空");
        }
        String dateText = normalizeDate(command.getPickupDate(), "提货日期");
        LocalDate pickupDate = LocalDate.parse(dateText, DATE_FORMATTER);
        List<Long> orderIds = normalizeOrderIds(command.getOrderIds());

        // 1. 锁定自提点行（不校验启停：自提点停用仅限制新订单，不影响已有订单配送）
        DdPickupPoint point = ddPickupPointMapper.lockById(pickupPointId);
        if (point == null) {
            throw new BusinessException("自提点不存在或已删除");
        }

        // 2. 按订单ID升序加行锁，重新校验订单最新状态（不信任前端传入的状态/数量/自提点）
        List<DdOrder> lockedOrders = ddOrderMapper.lockByIds(orderIds);
        if (lockedOrders == null || lockedOrders.size() != orderIds.size()) {
            throw new BusinessException("部分订单不存在或已删除，请刷新后重试");
        }
        Map<Long, DdOrder> orderMap = new HashMap<>();
        for (DdOrder order : lockedOrders) {
            orderMap.put(order.getId(), order);
        }
        for (Long orderId : orderIds) {
            DdOrder order = orderMap.get(orderId);
            if (order == null) {
                throw new BusinessException("部分订单不存在或已删除，请刷新后重试");
            }
            if (!Objects.equals(order.getPickupPointId(), pickupPointId)) {
                throw new BusinessException("订单" + order.getOrderNo() + "不属于所选自提点，请刷新后重试");
            }
            if (!dateText.equals(formatPickupDate(order.getPickupDate()))) {
                throw new BusinessException("订单" + order.getOrderNo() + "不属于所选提货日期，请刷新后重试");
            }
            if (!OrderConstants.canJoinDeliveryBatch(order.getOrderStatus(), order.getPayStatus())) {
                throw new BusinessException("订单" + order.getOrderNo() + "当前不满足待配送条件，请刷新后重试");
            }
        }

        // 2.1 存在待审核/审核通过退款申请的订单不得继续加入新的配送批次（订单行锁串行化同一订单退款申请）
        List<Long> activeRefundOrderIds = ddRefundMapper.selectActiveOrderIds(orderIds);
        if (activeRefundOrderIds != null && !activeRefundOrderIds.isEmpty()) {
            Long blockedOrderId = activeRefundOrderIds.get(0);
            DdOrder blockedOrder = orderMap.get(blockedOrderId);
            String blockedNo = blockedOrder == null ? String.valueOf(blockedOrderId) : blockedOrder.getOrderNo();
            throw new BusinessException("订单" + blockedNo + "存在待处理的退款申请，不能加入配送批次，请刷新后重试");
        }

        // 3. 同一订单只能加入一个配送批次（与 uk_delivery_order 唯一索引语义一致，包含历史逻辑删除记录）
        long assignedCount = ddDeliveryBatchOrderMapper.countByOrderIds(orderIds);
        if (assignedCount > 0) {
            throw new BusinessException("部分订单已分配到配送批次，请刷新后重试");
        }

        // 4. 创建批次主记录（状态 0 待配送），批次编号唯一索引冲突时重试
        Date now = new Date();
        DdDeliveryBatch batch = insertBatchWithUniqueNo(pickupPointId, pickupDate, command.getOperatorId(), now);

        // 5. 保存批次与订单关联关系（唯一索引冲突兜底：并发下同一订单重复分配时整体回滚）
        try {
            for (Long orderId : orderIds) {
                DdDeliveryBatchOrder relation = new DdDeliveryBatchOrder();
                relation.setBatchId(batch.getId());
                relation.setOrderId(orderId);
                relation.setCreateBy(command.getOperatorId());
                relation.setUpdateBy(command.getOperatorId());
                relation.setCreateTime(now);
                relation.setUpdateTime(now);
                relation.setIsDelete(0);
                int rows = ddDeliveryBatchOrderMapper.insert(relation);
                if (rows <= 0) {
                    throw new BusinessException("配送批次订单关联保存失败，请重试");
                }
            }
        } catch (DuplicateKeyException e) {
            log.warn("创建配送批次触发订单唯一约束冲突, pickupPointId={}, pickupDate={}", pickupPointId, dateText, e);
            throw new BusinessException("部分订单已分配到配送批次，请刷新后重试");
        }
        return batch.getId();
    }

    // ==================== 配送批次管理 ====================

    @Override
    public List<DeliveryBatchListVo> selectBatchList(DeliveryBatchQuery query) {
        DeliveryBatchQuery condition = normalizeBatchQuery(query);
        List<DeliveryBatchListVo> list = ddDeliveryBatchMapper.selectBatchList(condition);
        return list == null ? new ArrayList<>() : list;
    }

    @Override
    public DeliveryBatchDetailVo selectBatchDetail(Long batchId) {
        if (batchId == null) {
            throw new BusinessException("配送批次ID不能为空");
        }
        DeliveryBatchDetailVo detail = ddDeliveryBatchMapper.selectBatchDetail(batchId);
        if (detail == null) {
            throw new BusinessException("配送批次不存在或已删除");
        }
        fillBatchDetail(detail);
        return detail;
    }

    // ==================== 确认发货 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public boolean dispatchBatch(Long batchId, Long operatorId) {
        if (batchId == null) {
            throw new BusinessException("配送批次ID不能为空");
        }
        if (operatorId == null) {
            throw new BusinessException("未获取到操作人信息");
        }
        // 锁顺序：dd_delivery_batch -> dd_order（按ID升序）
        DdDeliveryBatch batch = ddDeliveryBatchMapper.lockBatchById(batchId);
        if (batch == null) {
            throw new BusinessException("配送批次不存在或已删除");
        }
        // 重复发货幂等：已发货批次直接返回成功，不重复修改状态、不覆盖原发货时间
        if (Objects.equals(batch.getStatus(), OrderConstants.BATCH_STATUS_DELIVERING)) {
            return true;
        }
        if (Objects.equals(batch.getStatus(), OrderConstants.BATCH_STATUS_RECEIVED)) {
            throw new BusinessException("配送批次已确认收货，不可重复发货");
        }
        if (!Objects.equals(batch.getStatus(), OrderConstants.BATCH_STATUS_PENDING)) {
            throw new BusinessException("当前配送批次状态不可发货");
        }

        // 发货前重新校验批次内所有订单的关联关系、支付状态及订单状态
        List<DdOrder> orders = lockAndVerifyBatchOrders(batch, OrderConstants.ORDER_STATUS_PENDING_DELIVERY);
        List<Long> orderIds = new ArrayList<>();
        for (DdOrder order : orders) {
            orderIds.add(order.getId());
        }

        Date now = new Date();
        // 条件更新批次：仅 0待配送 允许发货，校验实际更新行数
        int batchRows = ddDeliveryBatchMapper.update(null, Wrappers.<DdDeliveryBatch>lambdaUpdate()
                .eq(DdDeliveryBatch::getId, batchId)
                .eq(DdDeliveryBatch::getStatus, OrderConstants.BATCH_STATUS_PENDING)
                .set(DdDeliveryBatch::getStatus, OrderConstants.BATCH_STATUS_DELIVERING)
                .set(DdDeliveryBatch::getDispatchTime, now)
                .set(DdDeliveryBatch::getUpdateBy, operatorId)
                .set(DdDeliveryBatch::getUpdateTime, now));
        if (batchRows != 1) {
            throw new BusinessException("配送批次状态已变更，发货失败，请刷新后重试");
        }
        // 关联订单统一 待配送(1) -> 配送中(2)，校验更新记录数量，任一不符合整体回滚
        int orderRows = ddOrderMapper.update(null, Wrappers.<DdOrder>lambdaUpdate()
                .in(DdOrder::getId, orderIds)
                .eq(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY)
                .eq(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_PAID)
                .set(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_DELIVERING)
                .set(DdOrder::getDeliveryTime, now)
                .set(DdOrder::getUpdateBy, operatorId)
                .set(DdOrder::getUpdateTime, now));
        if (orderRows != orderIds.size()) {
            throw new BusinessException("部分订单状态已变更，发货失败，请刷新后重试");
        }
        log.info("配送批次确认发货, batchId={}, batchNo={}, orderCount={}, operatorId={}",
                batchId, batch.getBatchNo(), orderIds.size(), operatorId);
        return true;
    }

    // ==================== 内部方法 ====================

    private DeliveryPendingQuery normalizePendingQuery(DeliveryPendingQuery query) {
        DeliveryPendingQuery condition = query == null ? new DeliveryPendingQuery() : query;
        condition.setPickupDate(normalizeOptionalDate(condition.getPickupDate(), "提货日期"));
        return condition;
    }

    private DeliveryBatchQuery normalizeBatchQuery(DeliveryBatchQuery query) {
        DeliveryBatchQuery condition = query == null ? new DeliveryBatchQuery() : query;
        condition.setBatchNo(condition.getBatchNo() == null ? null : condition.getBatchNo().trim());
        if (!StringUtils.hasText(condition.getBatchNo())) {
            condition.setBatchNo(null);
        }
        condition.setPickupDate(normalizeOptionalDate(condition.getPickupDate(), "提货日期"));
        Integer status = condition.getStatus();
        if (status != null && status != OrderConstants.BATCH_STATUS_PENDING
                && status != OrderConstants.BATCH_STATUS_DELIVERING
                && status != OrderConstants.BATCH_STATUS_RECEIVED) {
            throw new BusinessException("配送状态筛选不合法");
        }
        return condition;
    }

    private List<Long> normalizeOrderIds(List<Long> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            throw new BusinessException("请选择待配送订单");
        }
        Set<Long> uniqueIds = new LinkedHashSet<>();
        for (Long orderId : orderIds) {
            if (orderId == null) {
                throw new BusinessException("订单ID不能为空");
            }
            uniqueIds.add(orderId);
        }
        if (uniqueIds.isEmpty()) {
            throw new BusinessException("请选择待配送订单");
        }
        if (uniqueIds.size() > MAX_BATCH_ORDER_COUNT) {
            throw new BusinessException("单个批次最多包含" + MAX_BATCH_ORDER_COUNT + "个订单");
        }
        List<Long> sortedIds = new ArrayList<>(uniqueIds);
        // 统一按订单ID升序加锁，避免与其他批次/订单事务死锁
        sortedIds.sort(Long::compareTo);
        return sortedIds;
    }

    private DdDeliveryBatch insertBatchWithUniqueNo(Long pickupPointId, LocalDate pickupDate, Long operatorId, Date now) {
        for (int attempt = 0; attempt < MAX_BATCH_NO_ATTEMPTS; attempt++) {
            DdDeliveryBatch candidate = new DdDeliveryBatch();
            candidate.setBatchNo(generateBatchNo());
            candidate.setPickupPointId(pickupPointId);
            candidate.setPickupDate(java.sql.Date.valueOf(pickupDate));
            candidate.setStatus(OrderConstants.BATCH_STATUS_PENDING);
            candidate.setCreateBy(operatorId);
            candidate.setUpdateBy(operatorId);
            candidate.setCreateTime(now);
            candidate.setUpdateTime(now);
            candidate.setIsDelete(0);
            try {
                int rows = ddDeliveryBatchMapper.insert(candidate);
                if (rows <= 0 || candidate.getId() == null) {
                    throw new BusinessException("配送批次创建失败，请重试");
                }
                return candidate;
            } catch (DuplicateKeyException e) {
                log.warn("配送批次编号冲突，重试生成, batchNo={}", candidate.getBatchNo(), e);
            }
        }
        throw new BusinessException("配送批次编号生成冲突，请重试");
    }

    private String generateBatchNo() {
        return "PB" + LocalDateTime.now(OrderConstants.CHINA_ZONE).format(BATCH_NO_TIME_FORMATTER)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }

    /**
     * 按批次锁定关联订单并校验：关系存在、订单属于同一自提点/提货日期、已支付且处于期望状态
     *
     * @param expectedOrderStatus 期望的订单当前状态（待配送=发货校验）
     */
    private List<DdOrder> lockAndVerifyBatchOrders(DdDeliveryBatch batch, int expectedOrderStatus) {
        List<DdDeliveryBatchOrder> relations = ddDeliveryBatchOrderMapper.selectByBatchId(batch.getId());
        if (relations == null || relations.isEmpty()) {
            throw new BusinessException("配送批次中没有关联订单，无法继续操作");
        }
        List<Long> orderIds = new ArrayList<>();
        for (DdDeliveryBatchOrder relation : relations) {
            if (relation.getOrderId() != null && !orderIds.contains(relation.getOrderId())) {
                orderIds.add(relation.getOrderId());
            }
        }
        if (orderIds.isEmpty()) {
            throw new BusinessException("配送批次中没有关联订单，无法继续操作");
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
            if (!OrderConstants.isPaid(order.getPayStatus())) {
                throw new BusinessException("订单" + order.getOrderNo() + "支付状态异常，请刷新后重试");
            }
            if (!Objects.equals(order.getOrderStatus(), expectedOrderStatus)) {
                if (expectedOrderStatus == OrderConstants.ORDER_STATUS_PENDING_DELIVERY) {
                    throw new BusinessException("订单" + order.getOrderNo() + "当前不是待配送状态，发货失败");
                }
                throw new BusinessException("订单" + order.getOrderNo() + "当前不是配送中状态，收货失败");
            }
            ordered.add(order);
        }
        return ordered;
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

    private String groupKey(Long pickupPointId, String pickupDate) {
        return pickupPointId + "|" + (pickupDate == null ? "" : pickupDate);
    }

    private String normalizeDate(String value, String fieldLabel) {
        String text = value == null ? null : value.trim();
        if (!StringUtils.hasText(text)) {
            throw new BusinessException(fieldLabel + "不能为空");
        }
        return validateDateText(text, fieldLabel);
    }

    private String normalizeOptionalDate(String value, String fieldLabel) {
        String text = value == null ? null : value.trim();
        if (!StringUtils.hasText(text)) {
            return null;
        }
        return validateDateText(text, fieldLabel);
    }

    private String validateDateText(String text, String fieldLabel) {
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

    private String buildFullAddress(DdPickupPoint point) {
        StringBuilder sb = new StringBuilder();
        if (point.getProvince() != null) {
            sb.append(point.getProvince());
        }
        if (point.getCity() != null) {
            sb.append(point.getCity());
        }
        if (point.getDistrict() != null) {
            sb.append(point.getDistrict());
        }
        if (point.getAddress() != null) {
            sb.append(point.getAddress());
        }
        return sb.toString();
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
