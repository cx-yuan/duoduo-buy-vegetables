package com.ddmc.system.service.impl;

import java.util.List;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ddmc.common.constant.UserConstants;
import com.ddmc.common.exception.ServiceException;
import com.ddmc.common.utils.SecurityUtils;
import com.ddmc.common.utils.StringUtils;
import com.ddmc.framework.web.service.TokenService;
import com.ddmc.service.dto.leader.LeaderCreateCommand;
import com.ddmc.service.dto.leader.LeaderStatusCommand;
import com.ddmc.service.dto.leader.LeaderUpdateCommand;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.system.mapper.SysRoleMapper;
import com.ddmc.system.mapper.SysUserMapper;
import com.ddmc.system.model.SysRole;
import com.ddmc.system.model.SysUser;
import com.ddmc.system.service.ILeaderAccountService;
import com.ddmc.system.service.ISysUserService;

/**
 * 社区团长后台账号与团长档案联动服务实现（jsj-admin）
 */
@Service
public class LeaderAccountServiceImpl implements ILeaderAccountService
{
    /** 社区团长角色标识（按 role_key 查询，不写死角色ID） */
    private static final String LEADER_ROLE_KEY = "community_leader";
    /** 登录账号格式 */
    private static final Pattern USER_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{2,30}$");
    /** 手机号格式 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final int PASSWORD_MIN_LENGTH = 6;
    private static final int PASSWORD_MAX_LENGTH = 20;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private SysRoleMapper roleMapper;

    @Autowired
    private SysUserMapper userMapper;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private ILeaderManageService leaderManageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createLeader(LeaderCreateCommand command)
    {
        if (command == null)
        {
            throw new ServiceException("团长信息不能为空");
        }
        String userName = trim(command.getUserName());
        String password = command.getPassword() == null ? "" : command.getPassword();
        String leaderName = trim(command.getLeaderName());
        String phone = trim(command.getPhone());

        if (!StringUtils.isNotEmpty(userName) || !USER_NAME_PATTERN.matcher(userName).matches())
        {
            throw new ServiceException("登录账号需为2-30位字母、数字、下划线或中划线");
        }
        if (password.length() < PASSWORD_MIN_LENGTH || password.length() > PASSWORD_MAX_LENGTH)
        {
            throw new ServiceException("初始密码长度需为" + PASSWORD_MIN_LENGTH + "-" + PASSWORD_MAX_LENGTH + "位");
        }
        if (!StringUtils.isNotEmpty(leaderName) || leaderName.length() > 64)
        {
            throw new ServiceException("团长姓名不能为空且长度不能超过64个字符");
        }
        if (!PHONE_PATTERN.matcher(phone).matches())
        {
            throw new ServiceException("手机号格式不正确");
        }

        // 角色通过 role_key 查询，不写死角色ID
        SysRole roleQuery = new SysRole();
        roleQuery.setRoleKey(LEADER_ROLE_KEY);
        roleQuery.setStatus(UserConstants.ROLE_NORMAL);
        List<SysRole> roles = roleMapper.selectRoleList(roleQuery);
        SysRole leaderRole = roles == null ? null : roles.stream()
                .filter(r -> LEADER_ROLE_KEY.equals(r.getRoleKey()) && "0".equals(r.getDelFlag()))
                .findFirst()
                .orElse(null);
        if (leaderRole == null)
        {
            throw new ServiceException("系统未配置社区团长角色(" + LEADER_ROLE_KEY + ")，请先执行增量SQL初始化角色");
        }

        SysUser user = new SysUser();
        user.setUserName(userName);
        user.setNickName(leaderName);
        user.setPhonenumber(phone);
        if (!userService.checkUserNameUnique(user))
        {
            throw new ServiceException("登录账号已存在：" + userName);
        }
        if (!userService.checkPhoneUnique(user))
        {
            throw new ServiceException("手机号已被其他后台账号使用：" + phone);
        }
        user.setPassword(SecurityUtils.encryptPassword(password));
        user.setStatus(UserConstants.NORMAL);
        user.setDelFlag("0");
        user.setCreateBy(command.getOperatorName());
        user.setRemark("社区团长账号");
        // 仅绑定社区团长角色，避免创建出高权限账号
        user.setRoleIds(new Long[] { leaderRole.getRoleId() });

        int rows = userService.insertUser(user);
        if (rows <= 0 || user.getUserId() == null)
        {
            throw new ServiceException("团长账号创建失败，请重试");
        }

        // 创建团长档案（同一事务，失败则回滚账号创建）
        leaderManageService.createLeaderRecord(user.getUserId(), leaderName, phone, command.getOperatorId());
        return user.getUserId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateLeader(LeaderUpdateCommand command)
    {
        // 更新团长档案（含字段校验），并同步后台账号昵称与手机号
        DdLeader updated = leaderManageService.updateLeaderProfile(command);
        int rows = userMapper.updateLeaderAccountProfile(updated.getUserId(), updated.getLeaderName(),
                updated.getPhone(), command.getOperatorName());
        if (rows <= 0)
        {
            throw new ServiceException("同步团长账号资料失败，请重试");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeLeaderStatus(LeaderStatusCommand command)
    {
        // 先由 jsj-service 校验启停条件并更新 dd_leader.status
        DdLeader leader = leaderManageService.changeLeaderStatus(command);
        // dd_leader.status(1启用/0停用) 与 sys_user.status(0正常/1停用) 语义不同，需转换后同步
        String sysStatus = Integer.valueOf(1).equals(leader.getStatus())
                ? UserConstants.NORMAL : UserConstants.USER_DISABLE;
        SysUser userUpdate = new SysUser();
        userUpdate.setUserId(leader.getUserId());
        userUpdate.setStatus(sysStatus);
        userUpdate.setUpdateBy(command.getOperatorName());
        int rows = userService.updateUserStatus(userUpdate);
        if (rows <= 0)
        {
            throw new ServiceException("同步团长账号状态失败，请重试");
        }
        if (Integer.valueOf(0).equals(leader.getStatus()))
        {
            // 停用后立即使已签发的后台Token失效，重新启用后需重新登录
            tokenService.delLoginUserByUserId(leader.getUserId());
        }
        return true;
    }

    @Override
    public boolean isLeaderAccount(Long userId)
    {
        return leaderManageService.isLeaderAccount(userId);
    }

    private String trim(String value)
    {
        return value == null ? "" : value.trim();
    }
}
