package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.delivery.LeaderOrderDetailVo;
import com.ddmc.service.dto.feedback.OrderSkuFeedbackRow;
import com.ddmc.service.dto.order.OrderDetailVo;
import com.ddmc.service.dto.order.OrderItemVo;
import com.ddmc.service.dto.verify.LeaderVerifyLogDetailVo;
import com.ddmc.service.dto.verify.LeaderVerifyLogListVo;
import com.ddmc.service.dto.verify.LeaderVerifyLogQuery;
import com.ddmc.service.dto.verify.PickupVerifyFeedbackRemindVo;
import com.ddmc.service.dto.verify.PickupVerifyOrderVo;
import com.ddmc.service.dto.verify.PickupVerifyResultVo;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.mapper.DdDeliveryFeedbackMapper;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.mapper.DdLeaderMapper;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.mapper.DdPickupVerifyLogMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.model.DdOrder;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.model.DdPickupVerifyLog;
import com.ddmc.service.model.DdRefund;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserSensitiveInfo;
import com.ddmc.service.redis.RedisCache;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.service.ILeaderPickupVerifyService;
import com.ddmc.service.support.OrderConstants;
import com.ddmc.service.support.PickupCodeSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 团长端提货核销服务实现（L05）
 *
 * <p>核销事务约定：</p>
 * <ul>
 *     <li>仅允许通过合法提货码核销，禁止仅传订单ID绕过提货码校验</li>
 *     <li>统一锁顺序：dd_leader（FOR UPDATE）-> dd_pickup_point（FOR UPDATE）-> dd_order（FOR UPDATE），
 *         与团长停用、自提点编辑、配送批次创建/发货/收货保持兼容</li>
 *     <li>订单状态 3待自提 -> 4已完成 使用行锁 + 条件更新，并保存 finish_time</li>
 *     <li>dd_pickup_verify_log 写入真实核销记录（uk_pickup_verify_order 唯一索引兜底并发重复核销），
 *         与订单状态修改处于同一事务，任一失败整体回滚</li>
 *     <li>核销不增减库存、不重复处理支付金额；原提货码保留在数据库作为历史记录</li>
 *     <li>日志中禁止输出完整提货码</li>
 * </ul>
 */
@Service
@Slf4j
public class LeaderPickupVerifyServiceImpl implements ILeaderPickupVerifyService {

    /** 提货码查询限流：每团长账户 60 秒内最多 20 次 */
    private static final int QUERY_RATE_LIMIT = 20;
    /** 提货码核销限流：每团长账户 60 秒内最多 10 次 */
    private static final int VERIFY_RATE_LIMIT = 10;
    /** 限流窗口（秒） */
    private static final int RATE_WINDOW_SECONDS = 60;
    /** 限流 Redis Key 前缀 */
    private static final String RATE_KEY_PREFIX = "dd:pickup:verify:rate:";
    /** 无效提货码/非本人自提点提货码统一错误提示（不泄露其他消费者及其他自提点订单信息） */
    private static final String PICKUP_CODE_INVALID_MSG = "提货码无效，请核对后重试";
    private static final DateTimeFormatter DATE_FORMATTER = OrderConstants.DATE_FORMATTER;
    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private ILeaderManageService leaderManageService;
    @Resource
    private DdLeaderMapper ddLeaderMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;
    @Resource
    private DdDeliveryBatchOrderMapper ddDeliveryBatchOrderMapper;
    @Resource
    private DdDeliveryFeedbackMapper ddDeliveryFeedbackMapper;
    @Resource
    private DdRefundMapper ddRefundMapper;
    @Resource
    private DdOrderMapper ddOrderMapper;
    @Resource
    private DdOrderItemMapper ddOrderItemMapper;
    @Resource
    private DdPickupVerifyLogMapper ddPickupVerifyLogMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private UserSensitiveInfoMapper userSensitiveInfoMapper;
    @Resource
    private RedisCache jsjServiceRedisCache;

    // ==================== 提货码查询 ====================

    @Override
    public PickupVerifyOrderVo queryByPickupCode(Long sysUserId, String pickupCode) {
        if (sysUserId == null) {
            throw new BusinessException("未获取到登录账号信息");
        }
        checkRateLimit(sysUserId, "query", QUERY_RATE_LIMIT);
        String code = PickupCodeSupport.normalizeAndValidate(pickupCode);
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        DdOrder order = ddOrderMapper.selectByPickupCode(code);
        if (order == null) {
            throw new BusinessException(PICKUP_CODE_INVALID_MSG);
        }
        // 校验订单归属当前团长负责的自提点；非本人自提点与无效提货码使用统一错误提示，不泄露其他自提点订单信息
        DdPickupPoint point = order.getPickupPointId() == null ? null : ddPickupPointMapper.selectById(order.getPickupPointId());
        if (point == null || !Objects.equals(point.getLeaderId(), leader.getId())) {
            throw new BusinessException(PICKUP_CODE_INVALID_MSG);
        }
        if (!OrderConstants.isPaid(order.getPayStatus())) {
            throw new BusinessException("订单未支付，不可核销");
        }
        if (OrderConstants.isCompleted(order.getOrderStatus())) {
            DdPickupVerifyLog existing = ddPickupVerifyLogMapper.selectByOrderId(order.getId());
            String timeText = existing != null && existing.getVerifyTime() != null
                    ? formatDateTime(existing.getVerifyTime()) : null;
            throw new BusinessException("该订单已核销" + (timeText == null ? "" : "，核销时间：" + timeText));
        }
        if (!OrderConstants.canVerifyPickup(order.getOrderStatus(), order.getPayStatus())) {
            throw new BusinessException("该订单当前状态不可核销");
        }
        if (ddOrderMapper.countReceivedBatchByOrderId(order.getId()) <= 0) {
            throw new BusinessException("订单关联配送批次尚未确认收货，暂不可核销");
        }
        // 存在待审核/审核通过的退款申请时暂停核销（退款申请被拒绝后恢复）
        if (ddRefundMapper.selectActiveByOrderId(order.getId()) != null) {
            throw new BusinessException("该订单存在待处理的退款申请，暂不可核销");
        }
        return buildVerifyOrderVo(order);
    }

    // ==================== 确认核销 ====================

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public PickupVerifyResultVo verifyPickupCode(Long sysUserId, String pickupCode, Long orderId) {
        if (sysUserId == null) {
            throw new BusinessException("未获取到登录账号信息");
        }
        checkRateLimit(sysUserId, "verify", VERIFY_RATE_LIMIT);
        // 后端再次严格校验提货码格式（去除前后空格、统一大写）；提货码必填，不允许仅凭订单ID核销
        String code = PickupCodeSupport.normalizeAndValidate(pickupCode);
        if (orderId == null) {
            throw new BusinessException("订单信息不能为空，请重新查询提货码");
        }
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);

        // 统一锁顺序：dd_leader -> dd_pickup_point -> dd_order
        DdLeader lockedLeader = ddLeaderMapper.lockById(leader.getId());
        if (lockedLeader == null) {
            throw new BusinessException("当前账号未绑定有效团长或账号/角色已失效，请联系平台管理员");
        }
        // 取得团长行锁后再次检查团长有效状态（团长启用 + 后台账号正常 + 社区团长角色有效），避免加锁期间被停用
        DdLeader validLeader = ddLeaderMapper.selectValidLeaderBySysUserId(sysUserId);
        if (validLeader == null || !Objects.equals(validLeader.getId(), lockedLeader.getId())
                || !Objects.equals(lockedLeader.getStatus(), 1)) {
            throw new BusinessException("当前账号未绑定有效团长或账号/角色已失效，请联系平台管理员");
        }
        // 按提货码定位订单（此时不加锁，仅用于按统一锁顺序先锁定所属自提点），并校验订单ID与实际提货码对应关系
        DdOrder snapshot = ddOrderMapper.selectByPickupCode(code);
        if (snapshot == null || !Objects.equals(snapshot.getId(), orderId)) {
            throw new BusinessException(PICKUP_CODE_INVALID_MSG);
        }
        DdPickupPoint lockedPoint = snapshot.getPickupPointId() == null ? null
                : ddPickupPointMapper.lockById(snapshot.getPickupPointId());
        if (lockedPoint == null || !Objects.equals(lockedPoint.getLeaderId(), lockedLeader.getId())) {
            throw new BusinessException(PICKUP_CODE_INVALID_MSG);
        }
        // 锁定订单行并基于最新数据复核订单ID、提货码对应关系、归属、支付状态及订单状态
        DdOrder order = ddOrderMapper.lockById(snapshot.getId());
        if (order == null || !Objects.equals(order.getId(), orderId) || !Objects.equals(order.getPickupCode(), code)) {
            throw new BusinessException(PICKUP_CODE_INVALID_MSG);
        }
        if (!Objects.equals(order.getPickupPointId(), lockedPoint.getId())) {
            throw new BusinessException(PICKUP_CODE_INVALID_MSG);
        }
        if (!OrderConstants.isPaid(order.getPayStatus())) {
            throw new BusinessException("订单未支付，不可核销");
        }
        // 存在待审核/审核通过的退款申请时暂停核销（已持有订单行锁，与退款申请/审核/执行串行）
        if (ddRefundMapper.selectActiveByOrderId(order.getId()) != null) {
            throw new BusinessException("该订单存在待处理的退款申请，暂不可核销");
        }
        // 重复核销幂等：返回原核销时间与原核销团长，不重复生成记录、不覆盖原核销人
        if (OrderConstants.isCompleted(order.getOrderStatus())) {
            DdPickupVerifyLog existing = ddPickupVerifyLogMapper.selectByOrderId(order.getId());
            if (existing != null) {
                return buildAlreadyResult(order, existing);
            }
            throw new BusinessException("订单已完成，无法重复核销");
        }
        if (!OrderConstants.canVerifyPickup(order.getOrderStatus(), order.getPayStatus())) {
            throw new BusinessException("订单当前状态不可核销");
        }
        if (ddOrderMapper.countReceivedBatchByOrderId(order.getId()) <= 0) {
            throw new BusinessException("订单关联配送批次尚未确认收货，暂不可核销");
        }
        DdPickupVerifyLog existingLog = ddPickupVerifyLogMapper.selectByOrderId(order.getId());
        if (existingLog != null) {
            throw new BusinessException("该订单已存在核销记录，请勿重复核销");
        }

        Date now = new Date();
        // 条件更新订单：仅 待自提(3) 且已支付 且提货码匹配 才可 3 -> 4，并保存 finish_time
        int rows = ddOrderMapper.update(null, Wrappers.<DdOrder>lambdaUpdate()
                .eq(DdOrder::getId, order.getId())
                .eq(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_PENDING_PICKUP)
                .eq(DdOrder::getPayStatus, OrderConstants.PAY_STATUS_PAID)
                .eq(DdOrder::getPickupCode, code)
                .set(DdOrder::getOrderStatus, OrderConstants.ORDER_STATUS_COMPLETED)
                .set(DdOrder::getFinishTime, now)
                .set(DdOrder::getUpdateBy, sysUserId)
                .set(DdOrder::getUpdateTime, now));
        if (rows != 1) {
            throw new BusinessException("订单状态已变更，核销失败，请刷新后重试");
        }
        // 写入真实核销记录（与订单状态修改同事务；uk_pickup_verify_order 唯一索引兜底并发重复核销）
        DdPickupVerifyLog verifyLog = new DdPickupVerifyLog();
        verifyLog.setOrderId(order.getId());
        verifyLog.setPickupPointId(lockedPoint.getId());
        verifyLog.setLeaderId(lockedLeader.getId());
        verifyLog.setPickupCode(code);
        verifyLog.setVerifyTime(now);
        verifyLog.setCreateBy(sysUserId);
        verifyLog.setUpdateBy(sysUserId);
        verifyLog.setCreateTime(now);
        verifyLog.setUpdateTime(now);
        verifyLog.setIsDelete(0);
        try {
            int logRows = ddPickupVerifyLogMapper.insert(verifyLog);
            if (logRows <= 0 || verifyLog.getId() == null) {
                throw new BusinessException("核销记录保存失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            // 仅记录异常类型与订单ID，禁止输出异常消息（避免泄露提货码等敏感信息）
            log.warn("提货核销触发唯一约束冲突, orderId={}, errorType={}", order.getId(), e.getClass().getSimpleName());
            throw new BusinessException("该订单已核销，请勿重复操作");
        }
        log.info("提货核销成功, orderId={}, pickupPointId={}, leaderId={}",
                order.getId(), lockedPoint.getId(), lockedLeader.getId());
        PickupVerifyResultVo result = new PickupVerifyResultVo();
        result.setOrderId(order.getId());
        result.setOrderNo(order.getOrderNo());
        result.setVerifyStatus(PickupVerifyResultVo.VERIFY_STATUS_SUCCESS);
        result.setVerifyTime(now);
        result.setLeaderId(lockedLeader.getId());
        result.setLeaderName(lockedLeader.getLeaderName());
        result.setMessage("核销成功");
        return result;
    }

    // ==================== 团长核销记录 ====================

    @Override
    public List<LeaderVerifyLogListVo> selectVerifyLogs(Long leaderId, LeaderVerifyLogQuery query) {
        if (leaderId == null) {
            throw new BusinessException("未获取到团长信息");
        }
        LeaderVerifyLogQuery condition = normalizeLogQuery(query);
        List<LeaderVerifyLogListVo> list = ddPickupVerifyLogMapper.selectLeaderVerifyLogList(leaderId, condition);
        if (list == null) {
            return new ArrayList<>();
        }
        for (LeaderVerifyLogListVo vo : list) {
            vo.setConsumerPhone(maskPhone(vo.getConsumerPhone()));
        }
        return list;
    }

    @Override
    public LeaderVerifyLogDetailVo selectVerifyLogDetail(Long sysUserId, Long logId) {
        if (logId == null) {
            throw new BusinessException("核销记录ID不能为空");
        }
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        LeaderVerifyLogDetailVo detail = ddPickupVerifyLogMapper.selectLeaderVerifyLogDetail(logId, leader.getId());
        if (detail == null) {
            throw new BusinessException("核销记录不存在或无权查看");
        }
        // 核销记录与真实订单关联：订单后续进入售后退款等状态时仍可查看历史核销详情，不限制当前订单状态
        DdOrder order = ddOrderMapper.selectById(detail.getOrderId());
        if (order == null) {
            throw new BusinessException("核销记录关联订单不存在");
        }
        DdPickupPoint point = order.getPickupPointId() == null ? null : ddPickupPointMapper.selectById(order.getPickupPointId());
        if (point == null || !Objects.equals(point.getLeaderId(), leader.getId())) {
            throw new BusinessException("核销记录不存在或无权查看");
        }
        detail.setOrderDetail(buildLeaderOrderDetail(order));
        return detail;
    }

    /**
     * 构建核销记录关联的订单详情（订单/商品/自提点快照，不返回完整提货码，手机号脱敏）
     */
    private LeaderOrderDetailVo buildLeaderOrderDetail(DdOrder order) {
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, order.getId())
                .orderByAsc(DdOrderItem::getId));
        OrderDetailVo orderVo = new OrderDetailVo();
        orderVo.setOrderId(order.getId());
        orderVo.setOrderNo(order.getOrderNo());
        orderVo.setUserId(order.getUserId());
        orderVo.setOrderStatus(order.getOrderStatus());
        orderVo.setPayStatus(order.getPayStatus());
        orderVo.setTotalQuantity(order.getTotalQuantity());
        orderVo.setTotalAmountCent(order.getTotalAmountCent());
        orderVo.setPaidAmountCent(order.getPaidAmountCent());
        orderVo.setRefundAmountCent(order.getRefundAmountCent());
        orderVo.setPickupPointId(order.getPickupPointId());
        orderVo.setPickupPointName(order.getPickupPointName());
        orderVo.setPickupPointAddress(order.getPickupPointAddress());
        orderVo.setPickupContactName(order.getPickupContactName());
        orderVo.setPickupContactPhone(order.getPickupContactPhone());
        orderVo.setPickupDate(formatPickupDate(order.getPickupDate()));
        // 团长端不返回完整提货码
        orderVo.setPickupCode(null);
        DdPickupVerifyLog verifyLog = ddPickupVerifyLogMapper.selectByOrderId(order.getId());
        orderVo.setVerified(verifyLog != null);
        orderVo.setVerifyTime(verifyLog == null ? null : verifyLog.getVerifyTime());
        orderVo.setRemark(order.getRemark());
        orderVo.setCancelReason(order.getCancelReason());
        orderVo.setPayTime(order.getPayTime());
        orderVo.setDeliveryTime(order.getDeliveryTime());
        orderVo.setReceiveTime(order.getReceiveTime());
        orderVo.setFinishTime(order.getFinishTime());
        orderVo.setCancelTime(order.getCancelTime());
        orderVo.setCreateTime(order.getCreateTime());
        orderVo.setUpdateTime(order.getUpdateTime());
        List<OrderItemVo> itemVos = new ArrayList<>();
        if (items != null) {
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
        }
        orderVo.setItems(itemVos);
        LeaderOrderDetailVo detailVo = new LeaderOrderDetailVo();
        detailVo.setOrder(orderVo);
        User user = order.getUserId() == null ? null : userMapper.selectById(order.getUserId());
        detailVo.setConsumerNickname(user == null ? "用户已删除" : user.getNickname());
        if (user != null) {
            detailVo.setConsumerAvatar(user.getAvatar());
        }
        UserSensitiveInfo sensitiveInfo = order.getUserId() == null ? null
                : userSensitiveInfoMapper.selectOne(new LambdaQueryWrapper<UserSensitiveInfo>()
                .eq(UserSensitiveInfo::getUserId, order.getUserId())
                .last("limit 1"));
        if (sensitiveInfo != null) {
            detailVo.setConsumerPhone(maskPhone(sensitiveInfo.getPhone()));
        }
        return detailVo;
    }

    // ==================== 内部方法 ====================

    /**
     * 按团长账户限流（复用现有 Redis：Lua 脚本原子完成计数与过期时间设置，历史无限期键会被补设过期）
     */
    private void checkRateLimit(Long sysUserId, String action, int limit) {
        String key = RATE_KEY_PREFIX + action + ":" + sysUserId;
        long count;
        try {
            count = jsjServiceRedisCache.incrementWithExpire(key, RATE_WINDOW_SECONDS);
        } catch (Exception e) {
            // Redis 异常时安全拒绝请求，不执行后续查询/核销
            log.warn("提货码操作限流检查异常, action={}, userId={}, errorType={}",
                    action, sysUserId, e.getClass().getSimpleName());
            throw new BusinessException("系统繁忙，请稍后重试");
        }
        if (count <= 0) {
            throw new BusinessException("系统繁忙，请稍后重试");
        }
        if (count > limit) {
            throw new BusinessException("操作过于频繁，请稍后再试");
        }
    }

    private PickupVerifyOrderVo buildVerifyOrderVo(DdOrder order) {
        PickupVerifyOrderVo vo = new PickupVerifyOrderVo();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setPickupPointId(order.getPickupPointId());
        vo.setPickupPointName(order.getPickupPointName());
        vo.setPickupPointAddress(order.getPickupPointAddress());
        vo.setPickupDate(formatPickupDate(order.getPickupDate()));
        vo.setTotalQuantity(order.getTotalQuantity());
        vo.setPaidAmountCent(order.getPaidAmountCent());
        vo.setOrderStatus(order.getOrderStatus());
        vo.setReceiveTime(order.getReceiveTime());
        vo.setPayTime(order.getPayTime());
        vo.setCreateTime(order.getCreateTime());
        User user = order.getUserId() == null ? null : userMapper.selectById(order.getUserId());
        vo.setConsumerNickname(user == null ? "用户已删除" : user.getNickname());
        UserSensitiveInfo sensitiveInfo = order.getUserId() == null ? null
                : userSensitiveInfoMapper.selectOne(new LambdaQueryWrapper<UserSensitiveInfo>()
                .eq(UserSensitiveInfo::getUserId, order.getUserId())
                .last("limit 1"));
        if (sensitiveInfo != null) {
            vo.setConsumerPhone(maskPhone(sensitiveInfo.getPhone()));
        }
        List<DdOrderItem> items = ddOrderItemMapper.selectList(Wrappers.<DdOrderItem>lambdaQuery()
                .eq(DdOrderItem::getOrderId, order.getId())
                .orderByAsc(DdOrderItem::getId));
        List<OrderItemVo> itemVos = new ArrayList<>();
        if (items != null) {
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
        }
        vo.setItems(itemVos);
        // 仅作提醒：根据当前订单涉及SKU汇总所属批次的真实异常反馈记录，不代表本订单实际缺货，不作为禁止核销依据
        vo.setFeedbackReminders(buildFeedbackReminders(order.getId(), items));
        return vo;
    }

    /**
     * 构建订单涉及商品的配送异常提醒（按 SKU 汇总所属批次短缺/破损/其他异常反馈数量）
     */
    private List<PickupVerifyFeedbackRemindVo> buildFeedbackReminders(Long orderId, List<DdOrderItem> items) {
        List<PickupVerifyFeedbackRemindVo> result = new ArrayList<>();
        if (orderId == null || items == null || items.isEmpty()) {
            return result;
        }
        Long batchId = ddDeliveryBatchOrderMapper.selectBatchIdByOrderId(orderId);
        if (batchId == null) {
            return result;
        }
        List<Long> skuIds = new ArrayList<>();
        Map<Long, DdOrderItem> itemMap = new HashMap<>();
        for (DdOrderItem item : items) {
            if (item.getSkuId() != null && !itemMap.containsKey(item.getSkuId())) {
                itemMap.put(item.getSkuId(), item);
                skuIds.add(item.getSkuId());
            }
        }
        if (skuIds.isEmpty()) {
            return result;
        }
        List<OrderSkuFeedbackRow> rows = ddDeliveryFeedbackMapper.selectOrderSkuFeedbackSummary(batchId, skuIds);
        if (rows == null || rows.isEmpty()) {
            return result;
        }
        Map<Long, PickupVerifyFeedbackRemindVo> remindMap = new LinkedHashMap<>();
        for (OrderSkuFeedbackRow row : rows) {
            if (row.getSkuId() == null) {
                continue;
            }
            PickupVerifyFeedbackRemindVo remind = remindMap.computeIfAbsent(row.getSkuId(), skuId -> {
                PickupVerifyFeedbackRemindVo vo = new PickupVerifyFeedbackRemindVo();
                DdOrderItem item = itemMap.get(skuId);
                vo.setSkuId(skuId);
                if (item != null) {
                    vo.setSpuName(item.getSpuName());
                    vo.setSkuName(item.getSkuName());
                    vo.setSpecText(item.getSpecText());
                }
                vo.setShortageQuantity(0);
                vo.setDamageQuantity(0);
                vo.setOtherQuantity(0);
                return vo;
            });
            int quantity = row.getQuantity() == null ? 0 : row.getQuantity();
            if (Objects.equals(row.getFeedbackType(), 1)) {
                remind.setShortageQuantity(remind.getShortageQuantity() + quantity);
            } else if (Objects.equals(row.getFeedbackType(), 2)) {
                remind.setDamageQuantity(remind.getDamageQuantity() + quantity);
            } else if (Objects.equals(row.getFeedbackType(), 3)) {
                remind.setOtherQuantity(remind.getOtherQuantity() + quantity);
            }
        }
        result.addAll(remindMap.values());
        return result;
    }

    private PickupVerifyResultVo buildAlreadyResult(DdOrder order, DdPickupVerifyLog existing) {
        PickupVerifyResultVo result = new PickupVerifyResultVo();
        result.setOrderId(order.getId());
        result.setOrderNo(order.getOrderNo());
        result.setVerifyStatus(PickupVerifyResultVo.VERIFY_STATUS_ALREADY);
        result.setVerifyTime(existing.getVerifyTime());
        result.setLeaderId(existing.getLeaderId());
        DdLeader verifyLeader = existing.getLeaderId() == null ? null : ddLeaderMapper.selectById(existing.getLeaderId());
        result.setLeaderName(verifyLeader == null ? null : verifyLeader.getLeaderName());
        String timeText = existing.getVerifyTime() == null ? null : formatDateTime(existing.getVerifyTime());
        result.setMessage("该订单已核销" + (timeText == null ? "" : "，核销时间：" + timeText));
        return result;
    }

    private LeaderVerifyLogQuery normalizeLogQuery(LeaderVerifyLogQuery query) {
        LeaderVerifyLogQuery condition = query == null ? new LeaderVerifyLogQuery() : query;
        String orderNo = condition.getOrderNo() == null ? null : condition.getOrderNo().trim();
        condition.setOrderNo(StringUtils.hasText(orderNo) ? orderNo : null);
        String verifyDate = condition.getVerifyDate() == null ? null : condition.getVerifyDate().trim();
        if (!StringUtils.hasText(verifyDate)) {
            condition.setVerifyDate(null);
        } else {
            if (!verifyDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
                throw new BusinessException("核销日期格式不正确，应为yyyy-MM-dd");
            }
            try {
                LocalDate.parse(verifyDate, DATE_FORMATTER);
            } catch (DateTimeParseException e) {
                throw new BusinessException("核销日期不是有效日期");
            }
            condition.setVerifyDate(verifyDate);
        }
        return condition;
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

    private String formatDateTime(Date date) {
        if (date == null) {
            return null;
        }
        return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.of(OrderConstants.CHINA_ZONE.getId()))
                .format(DATETIME_FORMATTER);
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
