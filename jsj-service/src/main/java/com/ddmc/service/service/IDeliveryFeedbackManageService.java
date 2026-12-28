package com.ddmc.service.service;

import com.ddmc.service.dto.feedback.AdminFeedbackDetailVo;
import com.ddmc.service.dto.feedback.AdminFeedbackListVo;
import com.ddmc.service.dto.feedback.AdminFeedbackQuery;

import java.util.List;

/**
 * 后台配送异常反馈查询服务（A12，只读）
 *
 * <p>管理员仅具备查询、追溯权限，不提供异常处理状态、审批、赔偿、退款等操作。</p>
 */
public interface IDeliveryFeedbackManageService {

    /**
     * 配送异常反馈列表（批次编号/自提点/反馈团长/异常类型/反馈时间范围筛选）
     */
    List<AdminFeedbackListVo> selectFeedbackList(AdminFeedbackQuery query);

    /**
     * 配送异常反馈详情（批次信息、自提点信息、反馈团长信息、涉及商品信息、异常反馈信息）
     */
    AdminFeedbackDetailVo selectFeedbackDetail(Long feedbackId);
}
