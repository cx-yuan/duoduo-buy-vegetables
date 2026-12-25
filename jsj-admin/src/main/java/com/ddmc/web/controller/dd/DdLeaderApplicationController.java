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
import com.ddmc.service.dto.leaderapply.LeaderApplicationApproveCommand;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListQuery;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListVo;
import com.ddmc.service.dto.leaderapply.LeaderApplicationRejectCommand;
import com.ddmc.service.service.ILeaderApplicationManageService;
import com.ddmc.system.service.ILeaderApplicationAuditService;

/**
 * 团长入驻审核（平台管理员，A09）
 *
 * <p>权限分离：列表 dd:leaderApplication:list、详情 dd:leaderApplication:query、审核 dd:leaderApplication:audit；
 * 仅平台管理员角色授予，社区团长无任何入驻审核权限。</p>
 */
@RestController
@RequestMapping("/dd/leaderApplication")
public class DdLeaderApplicationController extends BaseController
{
    @Resource
    private ILeaderApplicationManageService applicationManageService;

    @Resource
    private ILeaderApplicationAuditService applicationAuditService;

    /**
     * 分页查询团长入驻申请列表
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderApplication:list')")
    @GetMapping("/list")
    public TableDataInfo list(LeaderApplicationListQuery query)
    {
        startPage();
        List<LeaderApplicationListVo> list = applicationManageService.selectApplicationList(query);
        return getDataTable(list);
    }

    /**
     * 查询申请详情（申请信息、消费者基本信息、审核记录、关联团长与自提点）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderApplication:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(applicationManageService.selectApplicationDetail(id));
    }

    /**
     * 审核通过（创建团长后台账号、绑定社区团长角色、创建团长档案与自提点，并回写申请）
     * 初始密码仅用于创建账号，已排除出操作日志参数
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderApplication:audit')")
    @Log(title = "团长入驻审核", businessType = BusinessType.UPDATE, excludeParamNames = { "password" })
    @PostMapping("/approve")
    public AjaxResult approve(@RequestBody LeaderApplicationApproveCommand command)
    {
        command.setOperatorId(getUserId());
        command.setOperatorName(getUsername());
        applicationAuditService.approve(command);
        return success();
    }

    /**
     * 审核拒绝（仅待审核记录允许拒绝，必须填写拒绝原因；不创建团长账号及自提点）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderApplication:audit')")
    @Log(title = "团长入驻审核", businessType = BusinessType.UPDATE)
    @PostMapping("/reject")
    public AjaxResult reject(@RequestBody LeaderApplicationRejectCommand command)
    {
        command.setOperatorId(getUserId());
        return toAjax(applicationAuditService.reject(command));
    }
}
