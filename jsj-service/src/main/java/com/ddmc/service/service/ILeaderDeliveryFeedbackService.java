package com.ddmc.service.service;

import com.ddmc.service.dto.feedback.DeliveryFeedbackCreateCommand;
import com.ddmc.service.dto.feedback.FeedbackBatchOptionVo;
import com.ddmc.service.dto.feedback.FeedbackBatchSummaryVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackDetailVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackListVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackQuery;

import java.util.List;

/**
 * 团长端配送异常反馈服务（L06）
 *
 * <p>团长身份由当前登录后台账号解析真实 dd_leader，不接受客户端团长ID；
 * 仅可对本人的自提点下配送中/已收货批次提交异常反馈，商品与应配送数量均来自批次订单明细历史快照；
 * 异常反馈仅记录真实配送异常，不修改库存、订单金额、支付状态、配送状态或核销状态。</p>
 */
public interface ILeaderDeliveryFeedbackService {

    /**
     * 可反馈异常的配送批次选项（本人所属自提点，配送中/已收货）
     */
    List<FeedbackBatchOptionVo> selectBatchOptions(Long sysUserId);

    /**
     * 配送批次异常反馈汇总（批次信息 + 实际商品汇总：应配送数量/已反馈数量/可反馈数量）
     */
    FeedbackBatchSummaryVo selectBatchSummary(Long sysUserId, Long batchId);

    /**
     * 提交配送异常反馈（事务：锁序 dd_leader -> dd_pickup_point -> dd_delivery_batch 串行校验数量累计与重复提交）
     *
     * @return 反馈记录ID
     */
    Long submitFeedback(Long sysUserId, DeliveryFeedbackCreateCommand command);

    /**
     * 团长端反馈记录列表（仅本人所属自提点；leaderId 由管理端在 startPage 之前解析）
     */
    List<LeaderFeedbackListVo> selectFeedbackList(Long leaderId, LeaderFeedbackQuery query);

    /**
     * 团长端反馈记录详情（校验所属自提点归属）
     */
    LeaderFeedbackDetailVo selectFeedbackDetail(Long sysUserId, Long feedbackId);
}
