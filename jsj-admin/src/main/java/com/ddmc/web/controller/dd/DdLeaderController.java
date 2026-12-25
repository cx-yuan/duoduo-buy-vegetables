package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.leader.LeaderCreateCommand;
import com.ddmc.service.dto.leader.LeaderListQuery;
import com.ddmc.service.dto.leader.LeaderListVo;
import com.ddmc.service.dto.leader.LeaderStatusCommand;
import com.ddmc.service.dto.leader.LeaderUpdateCommand;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.system.service.ILeaderAccountService;

/**
 * 团长管理（平台管理员，A07）
 */
@RestController
@RequestMapping("/dd/leader")
public class DdLeaderController extends BaseController
{
    @Resource
    private ILeaderManageService leaderManageService;

    @Resource
    private ILeaderAccountService leaderAccountService;

    /**
     * 分页查询团长列表
     */
    @PreAuthorize("@ss.hasPermi('dd:leader:list')")
    @GetMapping("/list")
    public TableDataInfo list(LeaderListQuery query)
    {
        startPage();
        List<LeaderListVo> list = leaderManageService.selectLeaderList(query);
        return getDataTable(list);
    }

    /**
     * 查询团长详情（含所属自提点列表）
     */
    @PreAuthorize("@ss.hasPermi('dd:leader:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(leaderManageService.selectLeaderDetail(id));
    }

    /**
     * 新增团长（创建后台账号并绑定社区团长角色 + 创建团长档案）
     */
    @PreAuthorize("@ss.hasPermi('dd:leader:add')")
    @Log(title = "团长管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody LeaderCreateCommand command)
    {
        command.setOperatorId(getUserId());
        command.setOperatorName(getUsername());
        Long userId = leaderAccountService.createLeader(command);
        return success(userId);
    }

    /**
     * 修改团长姓名/手机号
     */
    @PreAuthorize("@ss.hasPermi('dd:leader:edit')")
    @Log(title = "团长管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody LeaderUpdateCommand command)
    {
        if (command.getId() == null)
        {
            return error("团长ID不能为空");
        }
        command.setOperatorId(getUserId());
        command.setOperatorName(getUsername());
        leaderAccountService.updateLeader(command);
        return success();
    }

    /**
     * 启用/停用团长（同步后台账号状态并撤销已签发Token）
     */
    @PreAuthorize("@ss.hasPermi('dd:leader:status')")
    @Log(title = "团长启停", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody LeaderStatusCommand command)
    {
        if (command.getId() == null || command.getStatus() == null)
        {
            return error("团长ID和状态不能为空");
        }
        command.setOperatorId(getUserId());
        command.setOperatorName(getUsername());
        return toAjax(leaderAccountService.changeLeaderStatus(command));
    }
}
