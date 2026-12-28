package com.ddmc.service.service;

import com.ddmc.service.dto.refund.RefundApplyCommand;
import com.ddmc.service.dto.refund.RefundApplyInfoVo;
import com.ddmc.service.dto.refund.RefundApplyResultVo;
import com.ddmc.service.dto.refund.RefundDetailVo;
import com.ddmc.service.dto.refund.RefundListQuery;
import com.ddmc.service.dto.refund.RefundPageVo;

/**
 * 消费者售后退款服务（C12：整单全额退款申请、进度查询）
 *
 * <p>仅支持整单全额退款，不实现部分退款/退货物流/真实第三方支付退款；
 * 提交申请不修改订单及支付状态、不返还库存；退款金额由后端按实付与已退金额计算。</p>
 */
public interface IRefundService {

    /**
     * 退款申请页信息（订单摘要、实付/可退金额、是否可申请及拦截原因）
     */
    RefundApplyInfoVo getRefundApplyInfo(Long userId, Long orderId);

    /**
     * 提交退款申请（订单行锁串行化；同一订单同时仅允许一条待审核/审核通过的退款申请）
     */
    RefundApplyResultVo applyRefund(Long userId, RefundApplyCommand command);

    /**
     * 我的售后记录分页列表（全部/待审核/待退款/审核拒绝/已退款）
     */
    RefundPageVo selectMyRefunds(Long userId, RefundListQuery query);

    /**
     * 售后详情（仅本人退款记录，含凭证图片、审核意见及退款进度）
     */
    RefundDetailVo selectMyRefundDetail(Long userId, Long refundId);
}
