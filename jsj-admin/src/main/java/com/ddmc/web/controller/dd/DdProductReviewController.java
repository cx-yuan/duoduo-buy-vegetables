package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.review.AdminReviewDetailVo;
import com.ddmc.service.dto.review.AdminReviewListVo;
import com.ddmc.service.dto.review.AdminReviewQuery;
import com.ddmc.service.dto.review.ReviewStatusCommand;
import com.ddmc.service.service.IReviewManageService;

/**
 * 后台商品评价管理（平台管理员，A15）
 *
 * <p>仅提供分页列表、详情、显示/隐藏（展示状态修改）接口；
 * 不提供修改评分/内容/评价人/关联订单或删除评价接口，不向社区团长开放。</p>
 */
@RestController
@RequestMapping("/dd/review")
public class DdProductReviewController extends BaseController
{
    @Resource
    private IReviewManageService reviewManageService;

    /**
     * 分页查询商品评价列表（商品名称/订单编号/消费者/评分/展示状态/评价时间范围）
     */
    @PreAuthorize("@ss.hasPermi('dd:review:list')")
    @GetMapping("/list")
    public TableDataInfo list(AdminReviewQuery query)
    {
        startPage();
        List<AdminReviewListVo> list = reviewManageService.selectReviewList(query);
        return getDataTable(list);
    }

    /**
     * 查询商品评价详情（评价人基本信息、评分内容、展示状态、关联订单、商品及规格历史快照）
     */
    @PreAuthorize("@ss.hasPermi('dd:review:query')")
    @GetMapping("/{reviewId}")
    public AjaxResult getInfo(@PathVariable("reviewId") Long reviewId)
    {
        AdminReviewDetailVo detail = reviewManageService.selectReviewDetail(reviewId);
        return success(detail);
    }

    /**
     * 修改评价展示状态（0隐藏 1显示；隐藏不等于删除，记录后台操作人及操作日志）
     */
    @PreAuthorize("@ss.hasPermi('dd:review:status')")
    @Log(title = "商品评价管理", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public AjaxResult changeStatus(@RequestBody ReviewStatusCommand command)
    {
        if (command == null)
        {
            return error("评价状态参数不能为空");
        }
        // 操作人取当前登录后台账号ID，不接收前端传值
        command.setOperatorId(getUserId());
        return toAjax(reviewManageService.changeStatus(command));
    }
}
