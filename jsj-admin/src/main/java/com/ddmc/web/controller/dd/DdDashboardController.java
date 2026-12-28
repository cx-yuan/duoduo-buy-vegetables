package com.ddmc.web.controller.dd;

import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.service.service.IDashboardService;

/**
 * 首页工作台统计接口（A18 平台管理员 / L01 社区团长）
 *
 * <p>仅用于只读统计：平台全局统计接口仅允许平台管理员角色访问，社区团长无权访问；
 * 团长工作台接口仅允许社区团长角色访问，且服务端按当前登录账号解析真实团长及所属自提点，
 * 不接收客户端传入的团长ID。权限标识由 V019 分别授予 platform_admin / community_leader。</p>
 */
@RestController
@RequestMapping("/dd/dashboard")
public class DdDashboardController extends BaseController
{
    @Resource
    private IDashboardService dashboardService;

    /**
     * 平台管理员工作台统计（今日核心指标、最近7/30天销售趋势、运营待办计数）
     */
    @PreAuthorize("@ss.hasPermi('dd:dashboard:platform') and @ss.hasRole('platform_admin')")
    @GetMapping("/platform")
    public AjaxResult platform()
    {
        return success(dashboardService.getPlatformDashboard());
    }

    /**
     * 社区团长工作台统计（仅当前登录团长所属自提点）
     */
    @PreAuthorize("@ss.hasPermi('dd:dashboard:leader') and @ss.hasRole('community_leader')")
    @GetMapping("/leader")
    public AjaxResult leader()
    {
        return success(dashboardService.getLeaderDashboard(getUserId()));
    }
}
