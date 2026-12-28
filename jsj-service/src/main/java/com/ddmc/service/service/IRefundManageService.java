package com.ddmc.service.service;

import com.ddmc.service.dto.refund.AdminRefundAuditCommand;
import com.ddmc.service.dto.refund.AdminRefundAuditResultVo;
import com.ddmc.service.dto.refund.AdminRefundDetailVo;
import com.ddmc.service.dto.refund.AdminRefundExecuteResultVo;
import com.ddmc.service.dto.refund.AdminRefundListVo;
import com.ddmc.service.dto.refund.AdminRefundQuery;

import java.util.List;

/**
 * 后台售后退款管理服务（A14：查询、审核、模拟退款）
 *
 * <p>不提供任意修改退款状态、退款金额、删除退款记录的接口；
 * 审核通过不修改订单/支付状态、不返还库存；模拟退款按履约情况处理库存。</p>
 */
public interface IRefundManageService {

    /**
     * 退款申请列表（退款单号/订单编号/消费者/自提点/退款状态/申请时间范围）
     */
    List<AdminRefundListVo> selectRefundList(AdminRefundQuery query);

    /**
     * 退款详情（申请信息、消费者、订单、商品快照、自提点及配送状态、凭证、审核及退款记录）
     */
    AdminRefundDetailVo selectRefundDetail(Long refundId);

    /**
     * 受控读取退款凭证图片：校验退款记录存在、图片属于该退款记录及对应消费者后返回文件内容
     */
    com.ddmc.service.dto.refund.RefundProofFileVo loadRefundProof(Long refundId, String path);

    /**
     * 审核退款申请（仅待审核可审核；拒绝必须填写原因；审核通过不执行退款）
     */
    AdminRefundAuditResultVo auditRefund(AdminRefundAuditCommand command);

    /**
     * 模拟退款（仅审核通过可执行；同一事务更新退款记录、订单状态/支付状态/已退款金额并按规则处理库存；
     * 已退款重复请求幂等返回原退款结果）
     */
    AdminRefundExecuteResultVo executeRefund(Long refundId, Long operatorId);
}
