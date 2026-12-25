package com.ddmc.web.controller.dd;

import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.pickup.LeaderPickupPointUpdateCommand;
import com.ddmc.service.service.IPickupPointManageService;

/**
 * 团长端自提点管理（L02）
 *
 * <p>按当前登录后台账号（sys_user.user_id）解析团长并校验自提点归属，
 * 不信任前端传入的团长ID，仅允许维护联系人、联系电话、营业时间。</p>
 */
@RestController
@RequestMapping("/dd/leaderPickupPoint")
public class DdLeaderPickupPointController extends BaseController
{
    @Resource
    private IPickupPointManageService pickupPointManageService;

    /**
     * 查询本人负责的自提点列表
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderPickup:list')")
    @GetMapping("/list")
    public AjaxResult list()
    {
        return success(pickupPointManageService.selectLeaderPickupPoints(getUserId()));
    }

    /**
     * 维护本人自提点的联系方式（联系人、联系电话、营业时间）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderPickup:edit')")
    @Log(title = "团长自提点维护", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody LeaderPickupPointUpdateCommand command)
    {
        if (command.getPickupPointId() == null)
        {
            return error("自提点ID不能为空");
        }
        // 操作人取当前登录后台账号ID（sys_user.user_id），由服务端解析团长并校验归属
        command.setOperatorId(getUserId());
        return toAjax(pickupPointManageService.updateLeaderPickupPoint(command));
    }
}
