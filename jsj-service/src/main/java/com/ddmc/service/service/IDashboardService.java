package com.ddmc.service.service;

import com.ddmc.service.dto.dashboard.LeaderDashboardVo;
import com.ddmc.service.dto.dashboard.PlatformDashboardVo;

/**
 * 首页工作台统计服务（A18 平台管理员 / L01 社区团长，只读统计）
 */
public interface IDashboardService {

    /**
     * 平台管理员工作台：今日核心指标、最近7/30天销售趋势及运营待办统计
     */
    PlatformDashboardVo getPlatformDashboard();

    /**
     * 社区团长工作台：仅统计当前登录后台账号对应团长所属自提点的待办数据
     *
     * @param sysUserId 当前登录后台账号ID（来自登录态，不接受客户端传入团长ID）
     */
    LeaderDashboardVo getLeaderDashboard(Long sysUserId);
}
