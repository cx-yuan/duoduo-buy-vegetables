package com.ddmc.service.service;

import com.ddmc.service.dto.leaderapply.LeaderApplicationDetailVo;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListQuery;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListVo;
import com.ddmc.service.dto.leaderapply.LeaderApplicationRejectCommand;
import com.ddmc.service.dto.leaderapply.LeaderApplicationSubmitCommand;
import com.ddmc.service.dto.leaderapply.MyLeaderApplicationOverviewVo;
import com.ddmc.service.dto.leaderapply.MyLeaderApplicationVo;
import com.ddmc.service.model.DdLeaderApplication;

import java.util.List;

/**
 * 团长入驻申请业务服务（C14 消费者提交/查询 + A09 平台审核）
 *
 * <p>状态机：0待审核 → 1已通过 / 2已拒绝；仅待审核记录允许审核，审核后不可再次审核。
 * 同一用户存在待审核或已通过记录时禁止重复提交，已拒绝后允许重新提交且保留历史记录。</p>
 *
 * <p>锁顺序约定：申请提交与审核统一按「user 行 → dd_leader_application 行」顺序加锁。</p>
 */
public interface ILeaderApplicationManageService {

    // ==================== 消费者端（C14） ====================

    /**
     * 提交团长入驻申请（默认待审核；锁定用户行防止并发重复提交）
     */
    Long submitApplication(Long userId, LeaderApplicationSubmitCommand command);

    /**
     * 查询本人申请记录及当前是否可申请
     */
    MyLeaderApplicationOverviewVo selectMyApplications(Long userId);

    /**
     * 查询本人指定申请详情（校验数据归属，禁止查询他人申请）
     */
    MyLeaderApplicationVo selectMyApplicationDetail(Long userId, Long id);

    // ==================== 平台管理员（A09） ====================

    /**
     * 查询入驻申请列表（仅执行列表SQL，分页由调用方控制）
     */
    List<LeaderApplicationListVo> selectApplicationList(LeaderApplicationListQuery query);

    /**
     * 查询申请详情（含消费者基本信息、审核记录、关联团长与自提点）
     */
    LeaderApplicationDetailVo selectApplicationDetail(Long id);

    /**
     * 审核拒绝（仅待审核记录允许拒绝；不创建团长账号及自提点）
     */
    boolean rejectApplication(LeaderApplicationRejectCommand command);

    /**
     * 审核通过前置步骤：按「user 行 → 申请记录行」加锁并复核申请待审核、申请人账号状态正常、
     * 不存在其他已通过申请。必须在事务中调用，返回锁定后的申请记录。
     */
    DdLeaderApplication lockPendingForApprove(Long applicationId);

    /**
     * 审核通过收尾：更新申请审核状态、审核人、审核时间、审核意见及关联的团长/自提点ID
     */
    boolean completeApprove(Long applicationId, Long leaderId, Long pickupPointId, String auditRemark, Long operatorId);
}
