package com.ddmc.service.support;

import java.util.Objects;

/**
 * 售后退款业务规则判断（申请资格、执行等待原因、库存返还策略）
 *
 * <p>业务策略：</p>
 * <ul>
 *     <li>已支付且未全额退款的订单可申请整单全额退款（待配送/配送中/待自提/已完成）</li>
 *     <li>待配送且尚未分配配送批次：执行退款时按订单明细返还真实可售库存</li>
 *     <li>已分配配送批次但批次尚未确认收货：可申请、可提前审核，但暂不执行实际退款</li>
 *     <li>已收货/待自提/已完成：可退款，但不自动增加可售库存</li>
 * </ul>
 */
public final class RefundRuleSupport {

    /** 等待原因：配送批次未确认收货 */
    public static final String WAIT_BATCH_RECEIVE_MSG = "订单所属配送批次尚未确认收货，暂不可执行退款，请等待自提点确认收货";

    private RefundRuleSupport() {
    }

    /**
     * 申请退款拦截原因；返回 null 表示可申请
     */
    public static String resolveApplyBlockReason(Integer orderStatus, Integer payStatus,
                                                 long refundableAmountCent, boolean hasActiveRefund) {
        if (Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_PAY)) {
            return "待支付订单不可申请退款";
        }
        if (Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_CANCELED)) {
            return "已取消订单不可申请退款";
        }
        if (Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_REFUNDED)
                || Objects.equals(payStatus, OrderConstants.PAY_STATUS_REFUNDED)) {
            return "订单已退款，不可重复申请";
        }
        if (!Objects.equals(payStatus, OrderConstants.PAY_STATUS_PAID)) {
            return "订单未支付，不可申请退款";
        }
        if (refundableAmountCent <= 0) {
            return "订单无可退金额";
        }
        if (hasActiveRefund) {
            return "该订单已有进行中的退款申请，请查看退款进度";
        }
        boolean allowedStatus = Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_DELIVERING)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_PICKUP)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_COMPLETED);
        if (!allowedStatus) {
            return "当前订单状态不可申请退款";
        }
        return null;
    }

    /**
     * 是否可执行模拟退款（仅审核通过且订单仍已支付、配送批次已确认收货或尚未分配批次）
     */
    public static boolean canExecuteRefund(Integer refundStatus, Integer orderStatus, Integer payStatus, Integer batchStatus) {
        if (!RefundConstants.isApproved(refundStatus)) {
            return false;
        }
        if (!Objects.equals(payStatus, OrderConstants.PAY_STATUS_PAID)) {
            return false;
        }
        boolean allowedStatus = Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_DELIVERING)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_PICKUP)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_COMPLETED);
        if (!allowedStatus) {
            return false;
        }
        if (batchStatus != null && batchStatus != OrderConstants.BATCH_STATUS_RECEIVED) {
            return false;
        }
        return true;
    }

    /**
     * 不可执行退款的原因；返回 null 表示可执行或当前状态本就不需执行
     */
    public static String resolveExecuteBlockReason(Integer refundStatus, Integer orderStatus,
                                                   Integer payStatus, Integer batchStatus) {
        if (!RefundConstants.isApproved(refundStatus)) {
            return null;
        }
        if (!Objects.equals(payStatus, OrderConstants.PAY_STATUS_PAID)) {
            return "订单支付状态已变更，不可执行退款";
        }
        boolean allowedStatus = Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_DELIVERING)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_PICKUP)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_COMPLETED);
        if (!allowedStatus) {
            return "订单当前状态不可执行退款";
        }
        if (batchStatus != null && batchStatus != OrderConstants.BATCH_STATUS_RECEIVED) {
            return WAIT_BATCH_RECEIVE_MSG;
        }
        return null;
    }

    /**
     * 退款进度等待原因（消费者/团长端展示）
     */
    public static String resolveWaitReason(Integer refundStatus, Integer orderStatus, Integer payStatus, Integer batchStatus) {
        if (!RefundConstants.isApproved(refundStatus)) {
            return null;
        }
        if (!Objects.equals(payStatus, OrderConstants.PAY_STATUS_PAID)) {
            return null;
        }
        if (batchStatus != null && batchStatus != OrderConstants.BATCH_STATUS_RECEIVED) {
            return WAIT_BATCH_RECEIVE_MSG;
        }
        return null;
    }

    /**
     * 退款成功时是否需要返还可售库存：仅「待配送且尚未分配配送批次」的订单返还真实库存
     */
    public static boolean shouldReturnStock(Integer orderStatus, Long batchId) {
        return Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY) && batchId == null;
    }
}
