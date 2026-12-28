package com.ddmc.service.support;

/**
 * 售后退款常量与状态判断（dd_refund.status：0待审核，1审核通过（待退款），2审核拒绝，3已退款）
 */
public final class RefundConstants {

    /** 退款状态：待审核 */
    public static final int STATUS_PENDING_AUDIT = 0;
    /** 退款状态：审核通过（待退款） */
    public static final int STATUS_APPROVED = 1;
    /** 退款状态：审核拒绝 */
    public static final int STATUS_REJECTED = 2;
    /** 退款状态：已退款 */
    public static final int STATUS_REFUNDED = 3;

    /** 审核结果：审核通过 */
    public static final int AUDIT_RESULT_APPROVE = 1;
    /** 审核结果：审核拒绝 */
    public static final int AUDIT_RESULT_REJECT = 2;

    /** 退款原因最大长度 */
    public static final int MAX_REASON_LENGTH = 128;
    /** 退款说明最大长度 */
    public static final int MAX_DESCRIPTION_LENGTH = 500;
    /** 退款凭证图片最大数量 */
    public static final int MAX_PROOF_IMAGE_COUNT = 3;
    /** 审核意见最大长度 */
    public static final int MAX_AUDIT_REMARK_LENGTH = 255;
    /** 单张凭证图片最大字节数（5MB） */
    public static final long MAX_PROOF_IMAGE_BYTES = 5L * 1024 * 1024;

    /** 退款单号生成最大重试次数 */
    public static final int MAX_REFUND_NO_ATTEMPTS = 3;

    /** 库存变动类型：退款返还（与 OrderConstants.STOCK_CHANGE_REFUND_RETURN 一致） */
    public static final int STOCK_CHANGE_REFUND_RETURN = 6;
    /** 库存流水操作人类型：后台用户 */
    public static final int OPERATOR_TYPE_ADMIN = 1;

    private RefundConstants() {
    }

    public static boolean isValidStatus(Integer status) {
        return status != null && status >= STATUS_PENDING_AUDIT && status <= STATUS_REFUNDED;
    }

    public static boolean isPendingAudit(Integer status) {
        return status != null && status == STATUS_PENDING_AUDIT;
    }

    public static boolean isApproved(Integer status) {
        return status != null && status == STATUS_APPROVED;
    }

    public static boolean isRejected(Integer status) {
        return status != null && status == STATUS_REJECTED;
    }

    public static boolean isRefunded(Integer status) {
        return status != null && status == STATUS_REFUNDED;
    }

    /**
     * 是否为进行中的退款申请（待审核或审核通过），进行中时暂停提货码展示/核销及禁止加入新配送批次
     */
    public static boolean isActive(Integer status) {
        return status != null && (status == STATUS_PENDING_AUDIT || status == STATUS_APPROVED);
    }
}
