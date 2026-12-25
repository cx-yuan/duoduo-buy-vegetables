package com.ddmc.system.service;

import com.ddmc.service.dto.leader.LeaderAccountResult;
import com.ddmc.service.dto.leader.LeaderCreateCommand;
import com.ddmc.service.dto.leader.LeaderStatusCommand;
import com.ddmc.service.dto.leader.LeaderUpdateCommand;

/**
 * 社区团长后台账号与团长档案联动服务（管理端）
 *
 * <p>负责复用若依系统用户体系创建团长账号、绑定 community_leader 角色、同步账号资料/状态与Token失效；
 * 团长档案（dd_leader）的业务规则位于 jsj-service 的 ILeaderManageService。</p>
 */
public interface ILeaderAccountService {

    /**
     * 新增团长：创建后台账号并绑定 community_leader 角色，同时创建团长档案（同一事务）
     *
     * @return 新建的后台账号ID（sys_user.user_id）
     */
    Long createLeader(LeaderCreateCommand command);

    /**
     * 新增团长并同时返回后台账号ID（sys_user.user_id）与团长档案ID（dd_leader.id），二者不可混淆
     * （团长入驻审核通过时需用 dd_leader.id 绑定自提点与回写申请记录）
     */
    LeaderAccountResult createLeaderAccount(LeaderCreateCommand command);

    /**
     * 修改团长姓名/手机号，并同步后台账号昵称与手机号（同一事务）
     */
    void updateLeader(LeaderUpdateCommand command);

    /**
     * 团长启停：更新 dd_leader.status 并同步 sys_user.status；停用时撤销其已签发的后台Token（同一事务）
     */
    boolean changeLeaderStatus(LeaderStatusCommand command);

    /**
     * 判断后台账号是否已绑定团长记录
     */
    boolean isLeaderAccount(Long userId);
}
