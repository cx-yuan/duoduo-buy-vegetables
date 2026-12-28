package com.ddmc.service.support;

import com.ddmc.service.dto.refund.OrderBatchInfoRow;

import java.util.Objects;

/**
 * 售后退款业务规则判断（申请资格、执行等待原因、库存返还策略）
 *
 * <p>业务策略：</p>
 * <ul>
 *     <li>已支付且未全额退款的订单可申请整单全额退款（待配送/配送中/待自提/已完成）</li>
 *     <li>已支付、待配送且尚未分配配送批次：执行退款时按订单明细返还真实可售库存</li>
 *     <li>已分配配送批次但批次尚未确认收货：可申请、可提前审核，但暂不执行实际退款</li>
 *     <li>已分配配送批次但批次数据缺失/已删除：视为配送关联数据异常，不可执行退款，需人工处理</li>
 *     <li>已收货/待自提/已完成：可退款，但不自动增加可售库存</li>
 * </ul>
 */
public final class RefundRuleSupport {

    /** 等待原因：配送批次未确认收货 */
    public static final String WAIT_BATCH_RECEIVE_MSG = "订单所属配送批次尚未确认收货，暂不可执行退款，请等待自提点确认收货";
    /** 配送关联数据异常提示 */
    public static final String BATCH_RELATION_ANOMALY_MSG = "订单配送批次关联数据异常，暂不可执行退款，请联系管理员处理";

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
        boolean allowedStatus = isRefundableOrderStatus(orderStatus);
        if (!allowedStatus) {
            return "当前订单状态不可申请退款";
        }
        return null;
    }

    /**
     * 配送关联数据异常：存在批次订单关联记录，但对应配送批次不存在或已删除（区别于从未分配批次）
     */
    public static boolean isBatchRelationAnomaly(OrderBatchInfoRow batchInfo) {
        return batchInfo != null && batchInfo.getBatchStatus() == null;
    }

    /**
     * 是否可执行模拟退款（仅审核通过且订单仍已支付；未分配批次或批次已确认收货可执行；关联数据异常不可执行）
     */
    public static boolean canExecuteRefund(Integer refundStatus, Integer orderStatus, Integer payStatus,
                                           OrderBatchInfoRow batchInfo) {
        if (!RefundConstants.isApproved(refundStatus)) {
            return false;
        }
        if (!Objects.equals(payStatus, OrderConstants.PAY_STATUS_PAID)) {
            return false;
        }
        if (!isRefundableOrderStatus(orderStatus)) {
            return false;
        }
        if (isBatchRelationAnomaly(batchInfo)) {
            return false;
        }
        if (batchInfo != null && batchInfo.getBatchStatus() != OrderConstants.BATCH_STATUS_RECEIVED) {
            return false;
        }
        return true;
    }

    /**
     * 不可执行退款的原因；返回 null 表示可执行或当前状态本就不需执行
     */
    public static String resolveExecuteBlockReason(Integer refundStatus, Integer orderStatus,
                                                   Integer payStatus, OrderBatchInfoRow batchInfo) {
        if (!RefundConstants.isApproved(refundStatus)) {
            return null;
        }
        if (!Objects.equals(payStatus, OrderConstants.PAY_STATUS_PAID)) {
            return "订单支付状态已变更，不可执行退款";
        }
        if (!isRefundableOrderStatus(orderStatus)) {
            return "订单当前状态不可执行退款";
        }
        if (isBatchRelationAnomaly(batchInfo)) {
            return BATCH_RELATION_ANOMALY_MSG;
        }
        if (batchInfo != null && batchInfo.getBatchStatus() != OrderConstants.BATCH_STATUS_RECEIVED) {
            return WAIT_BATCH_RECEIVE_MSG;
        }
        return null;
    }

    /**
     * 退款进度等待原因（消费者/团长端展示）
     */
    public static String resolveWaitReason(Integer refundStatus, Integer orderStatus, Integer payStatus,
                                           OrderBatchInfoRow batchInfo) {
        if (!RefundConstants.isApproved(refundStatus)) {
            return null;
        }
        if (!Objects.equals(payStatus, OrderConstants.PAY_STATUS_PAID)) {
            return null;
        }
        if (isBatchRelationAnomaly(batchInfo)) {
            return "订单配送批次关联数据异常，退款暂不可执行，请联系平台处理";
        }
        if (batchInfo != null && batchInfo.getBatchStatus() != OrderConstants.BATCH_STATUS_RECEIVED) {
            return WAIT_BATCH_RECEIVE_MSG;
        }
        return null;
    }

    /**
     * 退款成功时是否需要返还可售库存：仅「待配送且尚未分配配送批次（无任何批次关联记录）」的订单返还真实库存
     */
    public static boolean shouldReturnStock(Integer orderStatus, OrderBatchInfoRow batchInfo) {
        return Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY) && batchInfo == null;
    }

    private static boolean isRefundableOrderStatus(Integer orderStatus) {
        return Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_DELIVERY)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_DELIVERING)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_PENDING_PICKUP)
                || Objects.equals(orderStatus, OrderConstants.ORDER_STATUS_COMPLETED);
    }
}
