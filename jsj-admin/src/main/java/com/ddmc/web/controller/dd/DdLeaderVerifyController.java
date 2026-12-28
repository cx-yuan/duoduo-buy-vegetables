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
import com.ddmc.service.dto.verify.LeaderVerifyLogQuery;
import com.ddmc.service.dto.verify.LeaderVerifyLogListVo;
import com.ddmc.service.dto.verify.PickupCodeCommand;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.service.ILeaderPickupVerifyService;

/**
 * 团长端提货核销（社区团长，L05）
 *
 * <p>提货码查询与核销均使用 POST，避免完整提货码出现在 URL 与访问日志中；
 * 核销操作日志排除 pickupCode 参数，禁止记录可使用的完整提货码；
 * 团长身份由当前登录后台账号（sys_user.user_id）解析，不信任客户端团长ID。</p>
 */
@RestController
@RequestMapping("/dd/leaderVerify")
public class DdLeaderVerifyController extends BaseController
{
    @Resource
    private ILeaderManageService leaderManageService;

    @Resource
    private ILeaderPickupVerifyService leaderPickupVerifyService;

    /**
     * 按提货码查询待核销订单（只读，不修改订单状态）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderVerify:query')")
    @PostMapping("/query")
    public AjaxResult query(@RequestBody PickupCodeCommand command)
    {
        String pickupCode = command == null ? null : command.getPickupCode();
        return success(leaderPickupVerifyService.queryByPickupCode(getUserId(), pickupCode));
    }

    /**
     * 确认核销（提货码二次校验；订单 3->4 并写入核销记录；重复核销幂等返回原核销时间）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderVerify:verify')")
    @Log(title = "提货核销", businessType = BusinessType.UPDATE, excludeParamNames = { "pickupCode" })
    @PostMapping("/verify")
    public AjaxResult verify(@RequestBody PickupCodeCommand command)
    {
        String pickupCode = command == null ? null : command.getPickupCode();
        Long orderId = command == null ? null : command.getOrderId();
        return success(leaderPickupVerifyService.verifyPickupCode(getUserId(), pickupCode, orderId));
    }

    /**
     * 分页查询本人所属自提点的核销记录（订单编号/自提点/核销日期筛选，提货码脱敏）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderVerify:list')")
    @GetMapping("/log/list")
    public TableDataInfo logList(LeaderVerifyLogQuery query)
    {
        // 先解析当前登录团长，再 startPage，确保分页作用于列表查询SQL
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(getUserId());
        startPage();
        List<LeaderVerifyLogListVo> list = leaderPickupVerifyService.selectVerifyLogs(leader.getId(), query);
        return getDataTable(list);
    }

    /**
     * 查询本人所属自提点的核销记录详情（核销信息 + 订单详情快照）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderVerify:list')")
    @GetMapping("/log/{logId}")
    public AjaxResult logDetail(@PathVariable("logId") Long logId)
    {
        return success(leaderPickupVerifyService.selectVerifyLogDetail(getUserId(), logId));
    }
}
