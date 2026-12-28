package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.feedback.DeliveryFeedbackCreateCommand;
import com.ddmc.service.dto.feedback.LeaderFeedbackListVo;
import com.ddmc.service.dto.feedback.LeaderFeedbackQuery;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderDeliveryFeedbackService;
import com.ddmc.service.service.ILeaderManageService;

/**
 * 团长端配送异常反馈（社区团长，L06）
 *
 * <p>团长身份由当前登录后台账号（sys_user.user_id）解析，不信任客户端团长ID；
 * 所有批次、记录查询及提交均校验所属自提点归属，防止越权；
 * 反馈记录仅支持新增、列表与详情查询，不提供修改、删除入口。</p>
 */
@RestController
@RequestMapping("/dd/leaderFeedback")
public class DdLeaderFeedbackController extends BaseController
{
    @Resource
    private ILeaderManageService leaderManageService;

    @Resource
    private ILeaderDeliveryFeedbackService leaderDeliveryFeedbackService;

    /**
     * 可反馈异常的配送批次选项（本人所属自提点，配送中/已收货）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderFeedback:query')")
    @GetMapping("/batchOptions")
    public AjaxResult batchOptions()
    {
        return success(leaderDeliveryFeedbackService.selectBatchOptions(getUserId()));
    }

    /**
     * 查询配送批次异常反馈汇总（批次信息 + 实际商品汇总：应配送/已反馈/可反馈数量）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderFeedback:query')")
    @GetMapping("/batch/{batchId}/summary")
    public AjaxResult batchSummary(@PathVariable("batchId") Long batchId)
    {
        return success(leaderDeliveryFeedbackService.selectBatchSummary(getUserId(), batchId));
    }

    /**
     * 新增配送异常反馈（仅记录真实配送异常，不修改库存/订单/支付/配送/核销状态）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderFeedback:add')")
    @Log(title = "配送异常反馈", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody DeliveryFeedbackCreateCommand command)
    {
        if (command == null)
        {
            return error("反馈参数不能为空");
        }
        // 操作人取当前登录后台账号ID，服务端按真实团长与批次数据填写所属自提点/团长ID
        command.setOperatorId(getUserId());
        Long id = leaderDeliveryFeedbackService.submitFeedback(getUserId(), command);
        // 雪花ID统一按字符串返回，避免前端 JavaScript 精度丢失；使用 success(msg, data) 避免ID进入msg字段
        return AjaxResult.success("操作成功", id == null ? null : String.valueOf(id));
    }

    /**
     * 分页查询本人所属自提点的异常反馈记录（配送批次/自提点/异常类型/反馈日期筛选）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderFeedback:list')")
    @GetMapping("/list")
    public TableDataInfo list(LeaderFeedbackQuery query)
    {
        // 先解析当前登录团长，再 startPage，确保分页作用于列表查询SQL
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(getUserId());
        startPage();
        List<LeaderFeedbackListVo> list = leaderDeliveryFeedbackService.selectFeedbackList(leader.getId(), query);
        return getDataTable(list);
    }

    /**
     * 查询本人所属自提点的异常反馈详情
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderFeedback:query')")
    @GetMapping("/{feedbackId}")
    public AjaxResult getInfo(@PathVariable("feedbackId") Long feedbackId)
    {
        return success(leaderDeliveryFeedbackService.selectFeedbackDetail(getUserId(), feedbackId));
    }
}
