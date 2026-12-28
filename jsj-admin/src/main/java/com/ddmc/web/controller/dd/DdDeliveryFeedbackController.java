package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.service.dto.feedback.AdminFeedbackDetailVo;
import com.ddmc.service.dto.feedback.AdminFeedbackListVo;
import com.ddmc.service.dto.feedback.AdminFeedbackQuery;
import com.ddmc.service.service.IDeliveryFeedbackManageService;

/**
 * 后台配送异常管理（平台管理员，A12）
 *
 * <p>仅提供查询、追溯权限（列表与详情只读），不提供异常处理状态、审批、赔偿、退款等操作；
 * 前端可基于详情中的批次ID调用已有配送批次详情接口查看配送批次详情。</p>
 */
@RestController
@RequestMapping("/dd/deliveryFeedback")
public class DdDeliveryFeedbackController extends BaseController
{
    @Resource
    private IDeliveryFeedbackManageService deliveryFeedbackManageService;

    /**
     * 分页查询配送异常反馈列表（批次编号/自提点/反馈团长/异常类型/反馈时间范围）
     */
    @PreAuthorize("@ss.hasPermi('dd:deliveryFeedback:list')")
    @GetMapping("/list")
    public TableDataInfo list(AdminFeedbackQuery query)
    {
        startPage();
        List<AdminFeedbackListVo> list = deliveryFeedbackManageService.selectFeedbackList(query);
        return getDataTable(list);
    }

    /**
     * 查询配送异常反馈详情（配送批次、自提点、反馈团长、涉及商品、异常反馈信息）
     */
    @PreAuthorize("@ss.hasPermi('dd:deliveryFeedback:query')")
    @GetMapping("/{feedbackId}")
    public AjaxResult getInfo(@PathVariable("feedbackId") Long feedbackId)
    {
        AdminFeedbackDetailVo detail = deliveryFeedbackManageService.selectFeedbackDetail(feedbackId);
        return success(detail);
    }
}
