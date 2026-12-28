package com.ddmc.service.support;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/**
 * 订单状态常量与状态判断逻辑（统一维护，禁止在业务代码中散落魔法数字）
 *
 * <p>订单状态 order_status：0待支付，1待配送，2配送中，3待自提，4已完成，5已取消，6已退款</p>
 * <p>支付状态 pay_status：0未支付，1已支付，2已退款</p>
 */
public final class OrderConstants {

    /** 订单状态：待支付 */
    public static final int ORDER_STATUS_PENDING_PAY = 0;
    /** 订单状态：待配送 */
    public static final int ORDER_STATUS_PENDING_DELIVERY = 1;
    /** 订单状态：配送中 */
    public static final int ORDER_STATUS_DELIVERING = 2;
    /** 订单状态：待自提 */
    public static final int ORDER_STATUS_PENDING_PICKUP = 3;
    /** 订单状态：已完成 */
    public static final int ORDER_STATUS_COMPLETED = 4;
    /** 订单状态：已取消 */
    public static final int ORDER_STATUS_CANCELED = 5;
    /** 订单状态：已退款 */
    public static final int ORDER_STATUS_REFUNDED = 6;

    /** 支付状态：未支付 */
    public static final int PAY_STATUS_UNPAID = 0;
    /** 支付状态：已支付 */
    public static final int PAY_STATUS_PAID = 1;
    /** 支付状态：已退款 */
    public static final int PAY_STATUS_REFUNDED = 2;

    /** 配送批次状态：待配送 */
    public static final int BATCH_STATUS_PENDING = 0;
    /** 配送批次状态：配送中 */
    public static final int BATCH_STATUS_DELIVERING = 1;
    /** 配送批次状态：已收货 */
    public static final int BATCH_STATUS_RECEIVED = 2;

    /** 提货码长度（安全随机字母数字） */
    public static final int PICKUP_CODE_LENGTH = 8;

    /** 库存变动类型：下单扣减 */
    public static final int STOCK_CHANGE_ORDER_DEDUCT = 4;
    /** 库存变动类型：取消返还 */
    public static final int STOCK_CHANGE_CANCEL_RETURN = 5;
    /** 库存变动类型：退款返还（售后退款按规则返还真实库存） */
    public static final int STOCK_CHANGE_REFUND_RETURN = 6;

    /** 中国时区（提货日期与支付有效期统一按中国时区计算） */
    public static final ZoneId CHINA_ZONE = ZoneId.of("Asia/Shanghai");
    /** 日期格式 */
    public static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 订单备注最大长度 */
    public static final int MAX_REMARK_LENGTH = 255;
    /** 取消原因最大长度 */
    public static final int MAX_CANCEL_REASON_LENGTH = 255;
    /** 客户端请求标识最大长度 */
    public static final int MAX_REQUEST_ID_LENGTH = 64;
    /** 下单明确业务拒绝错误码（服务端确认未创建订单，前端据此清除暂存请求并提示业务错误） */
    public static final int ORDER_CREATE_REJECTED_CODE = 422;
    /** 下单请求标识已关联已有订单错误码（订单可能已创建，前端不可按明确未创建处理） */
    public static final int ORDER_REQUEST_ID_CONFLICT_CODE = 423;
    /** 列表分页默认/最大每页数量 */
    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 50;

    /** 待支付且未支付 */
    public static final String DEFAULT_CANCEL_REASON = "用户主动取消";

    private OrderConstants() {
    }

    /**
     * 是否为待支付且未支付（仅此状态允许支付或取消）
     */
    public static boolean isPendingPay(Integer orderStatus, Integer payStatus) {
        return orderStatus != null && orderStatus == ORDER_STATUS_PENDING_PAY
                && payStatus != null && payStatus == PAY_STATUS_UNPAID;
    }

    /**
     * 是否已支付
     */
    public static boolean isPaid(Integer payStatus) {
        return payStatus != null && payStatus == PAY_STATUS_PAID;
    }

    /**
     * 是否已取消
     */
    public static boolean isCanceled(Integer orderStatus) {
        return orderStatus != null && orderStatus == ORDER_STATUS_CANCELED;
    }

    /**
     * 是否已退款
     */
    public static boolean isRefunded(Integer orderStatus, Integer payStatus) {
        return (orderStatus != null && orderStatus == ORDER_STATUS_REFUNDED)
                || (payStatus != null && payStatus == PAY_STATUS_REFUNDED);
    }

    /**
     * 是否可支付（待支付未支付且尚未超过提货日期）
     *
     * @param orderStatus 订单状态
     * @param payStatus   支付状态
     * @param pickupDate  提货日期（yyyy-MM-dd）
     * @param today       当前中国时区日期（yyyy-MM-dd）
     */
    public static boolean canPay(Integer orderStatus, Integer payStatus, String pickupDate, String today) {
        if (!isPendingPay(orderStatus, payStatus)) {
            return false;
        }
        if (pickupDate == null || today == null) {
            return false;
        }
        // 今日下单、次日自提：仅在提货日期之前允许支付
        return today.compareTo(pickupDate) < 0;
    }

    /**
     * 是否可取消（仅待支付且未支付订单可由消费者取消）
     */
    public static boolean canCancel(Integer orderStatus, Integer payStatus) {
        return isPendingPay(orderStatus, payStatus);
    }

    /**
     * 是否已超过正常支付日期（待支付未支付且已到/超过提货日期）
     */
    public static boolean isPayExpired(Integer orderStatus, Integer payStatus, String pickupDate, String today) {
        return isPendingPay(orderStatus, payStatus) && !canPay(orderStatus, payStatus, pickupDate, today);
    }

    /**
     * 是否可加入配送批次：已支付、待配送且未退款
     */
    public static boolean canJoinDeliveryBatch(Integer orderStatus, Integer payStatus) {
        return orderStatus != null && orderStatus == ORDER_STATUS_PENDING_DELIVERY
                && payStatus != null && payStatus == PAY_STATUS_PAID;
    }

    /**
     * 是否可确认发货：订单处于待配送且已支付（未退款）
     */
    public static boolean canDispatchOrder(Integer orderStatus, Integer payStatus) {
        return canJoinDeliveryBatch(orderStatus, payStatus);
    }

    /**
     * 是否可确认收货：订单处于配送中且已支付（未退款）
     */
    public static boolean canReceiveOrder(Integer orderStatus, Integer payStatus) {
        return orderStatus != null && orderStatus == ORDER_STATUS_DELIVERING
                && payStatus != null && payStatus == PAY_STATUS_PAID;
    }

    /**
     * 消费者是否可查看完整有效提货码：仅本人已支付且处于待自提(3)的有效订单可查看；
     * 待支付、待配送、配送中、已完成、已取消、已退款均不返回有效提货码
     */
    public static boolean canShowPickupCode(Integer orderStatus, Integer payStatus) {
        return orderStatus != null && orderStatus == ORDER_STATUS_PENDING_PICKUP
                && payStatus != null && payStatus == PAY_STATUS_PAID;
    }

    /**
     * 是否可核销：已支付且待自提
     */
    public static boolean canVerifyPickup(Integer orderStatus, Integer payStatus) {
        return canShowPickupCode(orderStatus, payStatus);
    }

    /**
     * 是否已完成（已提货核销）
     */
    public static boolean isCompleted(Integer orderStatus) {
        return orderStatus != null && orderStatus == ORDER_STATUS_COMPLETED;
    }
}
