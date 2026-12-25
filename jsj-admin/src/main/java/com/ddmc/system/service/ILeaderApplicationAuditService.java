package com.ddmc.system.service;

import com.ddmc.service.dto.leaderapply.LeaderApplicationApproveCommand;
import com.ddmc.service.dto.leaderapply.LeaderApplicationRejectCommand;

/**
 * 团长入驻审核编排服务（管理端，A09）
 *
 * <p>审核通过需在一个事务内完成：锁定申请并复核 → 创建团长后台账号与角色 → 创建团长档案 →
 * 创建自提点 → 回写申请审核状态及关联ID，任一步骤失败整体回滚。</p>
 */
public interface ILeaderApplicationAuditService {

    /**
     * 审核通过：复用团长账号服务与自提点服务创建账号、团长档案与自提点，并回写申请记录
     *
     * @return 审核通过的申请ID
     */
    Long approve(LeaderApplicationApproveCommand command);

    /**
     * 审核拒绝：仅待审核记录允许拒绝，不创建团长账号及自提点
     */
    boolean reject(LeaderApplicationRejectCommand command);
}
