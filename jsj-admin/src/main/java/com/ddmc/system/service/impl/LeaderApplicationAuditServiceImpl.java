package com.ddmc.system.service.impl;

import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ddmc.common.exception.ServiceException;
import com.ddmc.common.utils.StringUtils;
import com.ddmc.service.dto.leader.LeaderAccountResult;
import com.ddmc.service.dto.leader.LeaderCreateCommand;
import com.ddmc.service.dto.leaderapply.LeaderApplicationApproveCommand;
import com.ddmc.service.dto.leaderapply.LeaderApplicationRejectCommand;
import com.ddmc.service.dto.pickup.PickupPointSaveCommand;
import com.ddmc.service.model.DdLeaderApplication;
import com.ddmc.service.service.ILeaderApplicationManageService;
import com.ddmc.service.service.IPickupPointManageService;
import com.ddmc.system.service.ILeaderAccountService;
import com.ddmc.system.service.ILeaderApplicationAuditService;

/**
 * 团长入驻审核编排服务实现（管理端，A09）
 *
 * <p>初始密码仅透传给团长账号服务用于 BCrypt 加密后创建后台账号，
 * 不在申请记录、审核结果或日志中保存/返回明文密码。</p>
 */
@Service
public class LeaderApplicationAuditServiceImpl implements ILeaderApplicationAuditService
{
    /** 后台登录账号格式（与团长管理保持一致） */
    private static final Pattern USER_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9_-]{2,30}$");
    /** 自提点编码格式（与自提点管理保持一致） */
    private static final Pattern POINT_CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    /** 联系电话格式 */
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private static final int PASSWORD_MIN_LENGTH = 6;
    private static final int PASSWORD_MAX_LENGTH = 20;
    private static final int MAX_POINT_CODE_LENGTH = 64;
    private static final int MAX_CONTACT_NAME_LENGTH = 64;
    private static final int MAX_PHONE_LENGTH = 20;
    private static final int MAX_BUSINESS_HOURS_LENGTH = 128;
    private static final int MAX_AUDIT_REMARK_LENGTH = 255;

    @Autowired
    private ILeaderApplicationManageService applicationManageService;

    @Autowired
    private ILeaderAccountService leaderAccountService;

    @Autowired
    private IPickupPointManageService pickupPointManageService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long approve(LeaderApplicationApproveCommand command)
    {
        validateApproveCommand(command);

        // 1. 按「user 行 → 申请记录行」加锁并复核：申请仍待审核、申请人账号正常、无其他已通过申请
        DdLeaderApplication application = applicationManageService.lockPendingForApprove(command.getId());

        // 2. 复用团长账号服务创建后台账号、绑定 community_leader 角色并创建团长档案
        LeaderCreateCommand createCommand = new LeaderCreateCommand();
        createCommand.setUserName(command.getUserName().trim());
        createCommand.setPassword(command.getPassword());
        createCommand.setLeaderName(application.getApplicantName());
        createCommand.setPhone(application.getPhone());
        createCommand.setOperatorId(command.getOperatorId());
        createCommand.setOperatorName(command.getOperatorName());
        LeaderAccountResult account = leaderAccountService.createLeaderAccount(createCommand);
        if (account == null || account.getLeaderId() == null)
        {
            // 注意：createLeaderAccount 返回的 leaderId 才是 dd_leader.id，不能误用 sys_user.user_id
            throw new ServiceException("团长档案创建失败，请重试");
        }

        // 3. 复用自提点服务创建自提点（负责人绑定 dd_leader.id；新增默认启用）
        PickupPointSaveCommand pointCommand = new PickupPointSaveCommand();
        pointCommand.setPointCode(command.getPointCode().trim());
        pointCommand.setPointName(application.getPointName());
        pointCommand.setProvince(application.getProvince());
        pointCommand.setCity(application.getCity());
        pointCommand.setDistrict(application.getDistrict());
        pointCommand.setAddress(application.getAddress());
        pointCommand.setLeaderId(account.getLeaderId());
        pointCommand.setContactName(command.getContactName().trim());
        pointCommand.setContactPhone(command.getContactPhone().trim());
        pointCommand.setBusinessHours(StringUtils.isNotEmpty(command.getBusinessHours())
                ? command.getBusinessHours().trim() : null);
        pointCommand.setOperatorId(command.getOperatorId());
        Long pickupPointId = pickupPointManageService.savePickupPoint(pointCommand);
        if (pickupPointId == null)
        {
            throw new ServiceException("自提点创建失败，请重试");
        }

        // 4. 回写申请记录：审核状态、审核人、审核时间、审核意见及关联的团长ID/自提点ID
        applicationManageService.completeApprove(application.getId(), account.getLeaderId(), pickupPointId,
                command.getAuditRemark(), command.getOperatorId());
        return application.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean reject(LeaderApplicationRejectCommand command)
    {
        if (command == null)
        {
            throw new ServiceException("审核参数不能为空");
        }
        if (command.getOperatorId() == null)
        {
            throw new ServiceException("未获取到审核人信息");
        }
        // 业务校验（拒绝原因必填、状态复核、加锁与条件更新）统一在 jsj-service 完成
        return applicationManageService.rejectApplication(command);
    }

    /**
     * 审核通过入参校验：只校验协议与字段格式，业务状态在加锁后复核
     */
    private void validateApproveCommand(LeaderApplicationApproveCommand command)
    {
        if (command == null)
        {
            throw new ServiceException("审核参数不能为空");
        }
        if (command.getId() == null)
        {
            throw new ServiceException("申请ID不能为空");
        }
        if (command.getOperatorId() == null)
        {
            throw new ServiceException("未获取到审核人信息");
        }
        String userName = command.getUserName() == null ? "" : command.getUserName().trim();
        if (!USER_NAME_PATTERN.matcher(userName).matches())
        {
            throw new ServiceException("登录账号需为2-30位字母、数字、下划线或中划线");
        }
        String password = command.getPassword() == null ? "" : command.getPassword();
        if (password.length() < PASSWORD_MIN_LENGTH || password.length() > PASSWORD_MAX_LENGTH)
        {
            throw new ServiceException("初始密码长度需为" + PASSWORD_MIN_LENGTH + "-" + PASSWORD_MAX_LENGTH + "位");
        }
        String pointCode = command.getPointCode() == null ? "" : command.getPointCode().trim();
        if (!StringUtils.isNotEmpty(pointCode))
        {
            throw new ServiceException("自提点编码不能为空");
        }
        if (pointCode.length() > MAX_POINT_CODE_LENGTH || !POINT_CODE_PATTERN.matcher(pointCode).matches())
        {
            throw new ServiceException("自提点编码只能为" + MAX_POINT_CODE_LENGTH + "位以内的字母、数字、下划线或中划线");
        }
        String contactName = command.getContactName() == null ? "" : command.getContactName().trim();
        if (!StringUtils.isNotEmpty(contactName))
        {
            throw new ServiceException("联系人不能为空");
        }
        if (contactName.length() > MAX_CONTACT_NAME_LENGTH)
        {
            throw new ServiceException("联系人长度不能超过" + MAX_CONTACT_NAME_LENGTH + "个字符");
        }
        String contactPhone = command.getContactPhone() == null ? "" : command.getContactPhone().trim();
        if (contactPhone.length() > MAX_PHONE_LENGTH || !PHONE_PATTERN.matcher(contactPhone).matches())
        {
            throw new ServiceException("联系电话格式不正确");
        }
        String businessHours = command.getBusinessHours() == null ? "" : command.getBusinessHours().trim();
        if (businessHours.length() > MAX_BUSINESS_HOURS_LENGTH)
        {
            throw new ServiceException("营业时间长度不能超过" + MAX_BUSINESS_HOURS_LENGTH + "个字符");
        }
        String auditRemark = command.getAuditRemark() == null ? "" : command.getAuditRemark().trim();
        if (auditRemark.length() > MAX_AUDIT_REMARK_LENGTH)
        {
            throw new ServiceException("审核意见长度不能超过" + MAX_AUDIT_REMARK_LENGTH + "个字符");
        }
    }
}
