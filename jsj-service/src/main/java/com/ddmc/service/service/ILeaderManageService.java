package com.ddmc.service.service;

import com.ddmc.service.dto.leader.LeaderDetailVo;
import com.ddmc.service.dto.leader.LeaderListQuery;
import com.ddmc.service.dto.leader.LeaderListVo;
import com.ddmc.service.dto.leader.LeaderOptionVo;
import com.ddmc.service.dto.leader.LeaderStatusCommand;
import com.ddmc.service.dto.leader.LeaderUpdateCommand;
import com.ddmc.service.model.DdLeader;

import java.util.List;

/**
 * 社区团长管理服务（dd_leader 业务规则与数据归属校验）
 */
public interface ILeaderManageService {

    /**
     * 查询团长列表（仅执行列表SQL，分页由调用方控制）
     */
    List<LeaderListVo> selectLeaderList(LeaderListQuery query);

    /**
     * 查询团长下拉选项（自提点负责人选择用）
     */
    List<LeaderOptionVo> selectLeaderOptions();

    /**
     * 查询团长详情（含所属自提点列表）
     */
    LeaderDetailVo selectLeaderDetail(Long leaderId);

    /**
     * 创建团长档案（后台账号由管理端创建后调用，须在同一事务中）
     */
    Long createLeaderRecord(Long userId, String leaderName, String phone, Long operatorId);

    /**
     * 修改团长姓名/手机号（返回更新后的团长，供管理端同步后台账号资料）
     */
    DdLeader updateLeaderProfile(LeaderUpdateCommand command);

    /**
     * 团长启停：校验启停条件并更新 dd_leader.status，返回更新后的团长（供管理端同步后台账号状态与Token失效）
     */
    DdLeader changeLeaderStatus(LeaderStatusCommand command);

    /**
     * 根据当前登录后台账号ID解析其负责的团长（L02 及后续团长业务复用）
     */
    DdLeader requireLeaderBySysUserId(Long sysUserId);

    /**
     * 根据当前登录后台账号ID查询团长个人中心资料（含所属自提点列表，不要求团长必须启用，供 L08 个人中心只读展示）
     */
    LeaderDetailVo selectLeaderProfileBySysUserId(Long sysUserId);

    /**
     * 判断后台账号是否已绑定团长记录（用于防止通用用户管理绕过团长状态/角色限制）
     */
    boolean isLeaderAccount(Long userId);
}
