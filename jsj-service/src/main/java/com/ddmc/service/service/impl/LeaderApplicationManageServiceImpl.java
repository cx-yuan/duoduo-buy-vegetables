package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.leader.LeaderDetailVo;
import com.ddmc.service.dto.leaderapply.LeaderApplicationDetailVo;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListQuery;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListVo;
import com.ddmc.service.dto.leaderapply.LeaderApplicationRejectCommand;
import com.ddmc.service.dto.leaderapply.LeaderApplicationSubmitCommand;
import com.ddmc.service.dto.leaderapply.MyLeaderApplicationOverviewVo;
import com.ddmc.service.dto.leaderapply.MyLeaderApplicationVo;
import com.ddmc.service.dto.pickup.PickupPointListVo;
import com.ddmc.service.mapper.DdLeaderApplicationMapper;
import com.ddmc.service.mapper.DdLeaderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.DdLeaderApplication;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserSensitiveInfo;
import com.ddmc.service.service.ILeaderApplicationManageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 团长入驻申请业务服务实现（jsj-service）
 *
 * <p>业务不变量：</p>
 * <ul>
 *     <li>同一消费者存在待审核(0)或已通过(1)的申请时，禁止再次提交；已拒绝(2)后允许重新提交，历史记录全部保留</li>
 *     <li>仅待审核(0)记录允许审核；审核通过/拒绝后不可再次审核（条件更新 + 加锁复核）</li>
 *     <li>审核拒绝不创建团长账号与自提点；审核通过由管理端编排创建账号、团长档案、自提点后再回写申请</li>
 *     <li>申请提交与审核统一按「user 行 → dd_leader_application 行」顺序加锁，避免并发重复申请与死锁</li>
 *     <li>消费者端仅能查询本人申请，禁止查询他人申请记录</li>
 * </ul>
 */
@Service
@Slf4j
public class LeaderApplicationManageServiceImpl implements ILeaderApplicationManageService {

    /** 审核状态：待审核 */
    public static final int AUDIT_PENDING = 0;
    /** 审核状态：已通过 */
    public static final int AUDIT_APPROVED = 1;
    /** 审核状态：已拒绝 */
    public static final int AUDIT_REJECTED = 2;

    /** 移动端账号状态：正常 */
    private static final int USER_STATUS_NORMAL = 1;

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");

    private static final int MAX_APPLICANT_NAME_LENGTH = 64;
    private static final int MAX_PHONE_LENGTH = 20;
    private static final int MAX_POINT_NAME_LENGTH = 128;
    private static final int MAX_REGION_LENGTH = 64;
    private static final int MAX_ADDRESS_LENGTH = 255;
    private static final int MAX_APPLY_REMARK_LENGTH = 500;
    private static final int MAX_AUDIT_REMARK_LENGTH = 255;

    @Resource
    private DdLeaderApplicationMapper ddLeaderApplicationMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private UserSensitiveInfoMapper userSensitiveInfoMapper;
    @Resource
    private DdLeaderMapper ddLeaderMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;

    // ==================== 消费者端（C14） ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long submitApplication(Long userId, LeaderApplicationSubmitCommand command) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (command == null) {
            throw new BusinessException("申请信息不能为空");
        }
        String applicantName = normalizeText(command.getApplicantName());
        String phone = normalizeText(command.getPhone());
        String pointName = normalizeText(command.getPointName());
        String province = normalizeText(command.getProvince());
        String city = normalizeText(command.getCity());
        String district = normalizeText(command.getDistrict());
        String address = normalizeText(command.getAddress());
        String applyRemark = normalizeText(command.getApplyRemark());
        validateSubmitFields(applicantName, phone, pointName, province, city, district, address, applyRemark);

        // 统一锁顺序第一步：锁定用户行（与审核、账号启停串行，防止并发重复提交）
        User user = userMapper.lockById(userId);
        if (user == null) {
            throw new BusinessException("账号不存在或已删除");
        }
        if (!Objects.equals(user.getStatus(), USER_STATUS_NORMAL)) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        // 锁定用户行后再检查是否存在阻断记录（待审核/已通过）
        Integer blockingStatus = ddLeaderApplicationMapper.selectBlockingStatus(userId);
        if (blockingStatus != null) {
            if (blockingStatus == AUDIT_PENDING) {
                throw new BusinessException("您已有待审核的入驻申请，请耐心等待审核结果");
            }
            throw new BusinessException("您已成为团长，无需重复申请");
        }

        DdLeaderApplication entity = new DdLeaderApplication();
        entity.setUserId(userId);
        entity.setApplicantName(applicantName);
        entity.setPhone(phone);
        entity.setPointName(pointName);
        entity.setProvince(province);
        entity.setCity(city);
        entity.setDistrict(district);
        entity.setAddress(address);
        entity.setApplyRemark(StringUtils.hasText(applyRemark) ? applyRemark : null);
        // 审核相关字段一律由服务端初始化，禁止前端指定
        entity.setAuditStatus(AUDIT_PENDING);
        entity.setIsDelete(0);
        Date now = new Date();
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        int rows = ddLeaderApplicationMapper.insert(entity);
        if (rows <= 0 || entity.getId() == null) {
            throw new BusinessException("申请提交失败，请稍后重试");
        }
        log.info("团长入驻申请已提交 applicationId={}, userId={}", entity.getId(), userId);
        return entity.getId();
    }

    @Override
    public MyLeaderApplicationOverviewVo selectMyApplications(Long userId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        List<MyLeaderApplicationVo> list = ddLeaderApplicationMapper.selectMyApplications(userId);
        if (list == null) {
            list = new ArrayList<>();
        }
        MyLeaderApplicationOverviewVo overview = new MyLeaderApplicationOverviewVo();
        overview.setApplications(list);
        Integer blockingStatus = null;
        // 列表按申请时间倒序，取最新一条阻断记录（待审核/已通过）作为当前申请状态
        for (MyLeaderApplicationVo vo : list) {
            if (Objects.equals(vo.getAuditStatus(), AUDIT_PENDING)
                    || Objects.equals(vo.getAuditStatus(), AUDIT_APPROVED)) {
                blockingStatus = vo.getAuditStatus();
                break;
            }
        }
        overview.setBlockingStatus(blockingStatus);
        overview.setCanApply(blockingStatus == null);
        return overview;
    }

    @Override
    public MyLeaderApplicationVo selectMyApplicationDetail(Long userId, Long id) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (id == null) {
            throw new BusinessException("申请ID不能为空");
        }
        // SQL 同时按 user_id 过滤，无法查询他人申请记录
        MyLeaderApplicationVo vo = ddLeaderApplicationMapper.selectMyApplicationDetail(userId, id);
        if (vo == null) {
            throw new BusinessException("申请记录不存在");
        }
        return vo;
    }

    // ==================== 平台管理员（A09） ====================

    @Override
    public List<LeaderApplicationListVo> selectApplicationList(LeaderApplicationListQuery query) {
        return ddLeaderApplicationMapper.selectApplicationList(
                query == null ? new LeaderApplicationListQuery() : query);
    }

    @Override
    public LeaderApplicationDetailVo selectApplicationDetail(Long id) {
        if (id == null) {
            throw new BusinessException("申请ID不能为空");
        }
        LeaderApplicationDetailVo detail = ddLeaderApplicationMapper.selectApplicationDetail(id);
        if (detail == null) {
            throw new BusinessException("申请记录不存在或已删除");
        }
        fillConsumerInfo(detail);
        fillApprovedInfo(detail);
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean rejectApplication(LeaderApplicationRejectCommand command) {
        if (command == null || command.getId() == null) {
            throw new BusinessException("申请ID不能为空");
        }
        String reason = normalizeText(command.getAuditRemark());
        if (!StringUtils.hasText(reason)) {
            throw new BusinessException("请填写拒绝原因");
        }
        if (reason.length() > MAX_AUDIT_REMARK_LENGTH) {
            throw new BusinessException("拒绝原因长度不能超过" + MAX_AUDIT_REMARK_LENGTH + "个字符");
        }
        if (command.getOperatorId() == null) {
            throw new BusinessException("未获取到审核人信息");
        }
        // 锁顺序：user 行 → 申请记录行（与提交、审核通过一致）
        DdLeaderApplication snapshot = ddLeaderApplicationMapper.selectById(command.getId());
        if (snapshot == null) {
            throw new BusinessException("申请记录不存在或已删除");
        }
        if (snapshot.getUserId() != null) {
            // 申请人账号可能已被删除，存在时先加锁保持锁顺序一致
            userMapper.lockById(snapshot.getUserId());
        }
        DdLeaderApplication locked = ddLeaderApplicationMapper.lockById(command.getId());
        if (locked == null) {
            throw new BusinessException("申请记录不存在或已删除");
        }
        if (!Objects.equals(locked.getAuditStatus(), AUDIT_PENDING)) {
            throw new BusinessException("该申请已审核，不能重复审核");
        }
        Date now = new Date();
        int rows = ddLeaderApplicationMapper.update(null, Wrappers.<DdLeaderApplication>lambdaUpdate()
                .eq(DdLeaderApplication::getId, locked.getId())
                .eq(DdLeaderApplication::getAuditStatus, AUDIT_PENDING)
                .set(DdLeaderApplication::getAuditStatus, AUDIT_REJECTED)
                .set(DdLeaderApplication::getAuditBy, command.getOperatorId())
                .set(DdLeaderApplication::getAuditTime, now)
                .set(DdLeaderApplication::getAuditRemark, reason)
                .set(DdLeaderApplication::getUpdateBy, command.getOperatorId())
                .set(DdLeaderApplication::getUpdateTime, now));
        if (rows <= 0) {
            throw new BusinessException("审核状态更新失败，请刷新后重试");
        }
        log.info("团长入驻申请已拒绝 applicationId={}, operatorId={}", locked.getId(), command.getOperatorId());
        return true;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY, rollbackFor = Exception.class)
    public DdLeaderApplication lockPendingForApprove(Long applicationId) {
        if (applicationId == null) {
            throw new BusinessException("申请ID不能为空");
        }
        DdLeaderApplication snapshot = ddLeaderApplicationMapper.selectById(applicationId);
        if (snapshot == null) {
            throw new BusinessException("申请记录不存在或已删除");
        }
        Long userId = snapshot.getUserId();
        if (userId == null) {
            throw new BusinessException("申请记录缺少申请人信息");
        }
        // 锁顺序第一步：锁定申请人用户行，并重新校验账号状态
        User user = userMapper.lockById(userId);
        if (user == null) {
            throw new BusinessException("申请人账号不存在或已删除，无法审核通过");
        }
        if (!Objects.equals(user.getStatus(), USER_STATUS_NORMAL)) {
            throw new BusinessException("申请人账号已被禁用，无法审核通过");
        }
        // 锁顺序第二步：锁定申请记录并复核状态与归属
        DdLeaderApplication locked = ddLeaderApplicationMapper.lockById(applicationId);
        if (locked == null) {
            throw new BusinessException("申请记录不存在或已删除");
        }
        if (!Objects.equals(locked.getUserId(), userId)) {
            throw new BusinessException("申请记录已变更，请刷新后重试");
        }
        if (!Objects.equals(locked.getAuditStatus(), AUDIT_PENDING)) {
            throw new BusinessException("该申请已审核，不能重复审核");
        }
        // 同一申请人只允许存在一条审核通过记录，避免重复创建团长账号与自提点（加锁当前读，避免 RR 快照漏读并发提交）
        if (ddLeaderApplicationMapper.selectApprovedIdForUpdate(userId, applicationId) != null) {
            throw new BusinessException("该申请人已有审核通过的入驻申请，不能重复通过");
        }
        return locked;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean completeApprove(Long applicationId, Long leaderId, Long pickupPointId, String auditRemark,
                                   Long operatorId) {
        if (applicationId == null || leaderId == null || pickupPointId == null) {
            throw new BusinessException("审核通过缺少必要关联信息");
        }
        if (operatorId == null) {
            throw new BusinessException("未获取到审核人信息");
        }
        String remark = normalizeText(auditRemark);
        if (remark.length() > MAX_AUDIT_REMARK_LENGTH) {
            throw new BusinessException("审核意见长度不能超过" + MAX_AUDIT_REMARK_LENGTH + "个字符");
        }
        Date now = new Date();
        int rows = ddLeaderApplicationMapper.update(null, Wrappers.<DdLeaderApplication>lambdaUpdate()
                .eq(DdLeaderApplication::getId, applicationId)
                .eq(DdLeaderApplication::getAuditStatus, AUDIT_PENDING)
                .set(DdLeaderApplication::getAuditStatus, AUDIT_APPROVED)
                .set(DdLeaderApplication::getAuditBy, operatorId)
                .set(DdLeaderApplication::getAuditTime, now)
                .set(DdLeaderApplication::getAuditRemark, StringUtils.hasText(remark) ? remark : null)
                .set(DdLeaderApplication::getLeaderId, leaderId)
                .set(DdLeaderApplication::getPickupPointId, pickupPointId)
                .set(DdLeaderApplication::getUpdateBy, operatorId)
                .set(DdLeaderApplication::getUpdateTime, now));
        if (rows <= 0) {
            throw new BusinessException("申请审核状态更新失败，请刷新后重试");
        }
        log.info("团长入驻申请审核通过 applicationId={}, leaderId={}, pickupPointId={}, operatorId={}",
                applicationId, leaderId, pickupPointId, operatorId);
        return true;
    }

    // ==================== 内部方法 ====================

    private void validateSubmitFields(String applicantName, String phone, String pointName, String province,
                                      String city, String district, String address, String applyRemark) {
        requireText(applicantName, "申请人姓名不能为空");
        if (applicantName.length() > MAX_APPLICANT_NAME_LENGTH) {
            throw new BusinessException("申请人姓名长度不能超过" + MAX_APPLICANT_NAME_LENGTH + "个字符");
        }
        requireText(phone, "联系电话不能为空");
        if (phone.length() > MAX_PHONE_LENGTH || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("联系电话格式不正确");
        }
        requireText(pointName, "拟经营自提点名称不能为空");
        if (pointName.length() > MAX_POINT_NAME_LENGTH) {
            throw new BusinessException("拟经营自提点名称长度不能超过" + MAX_POINT_NAME_LENGTH + "个字符");
        }
        requireText(province, "省份不能为空");
        requireText(city, "城市不能为空");
        requireText(district, "区县不能为空");
        if (province.length() > MAX_REGION_LENGTH || city.length() > MAX_REGION_LENGTH
                || district.length() > MAX_REGION_LENGTH) {
            throw new BusinessException("省、市、区县长度不能超过" + MAX_REGION_LENGTH + "个字符");
        }
        requireText(address, "详细地址不能为空");
        if (address.length() > MAX_ADDRESS_LENGTH) {
            throw new BusinessException("详细地址长度不能超过" + MAX_ADDRESS_LENGTH + "个字符");
        }
        if (applyRemark.length() > MAX_APPLY_REMARK_LENGTH) {
            throw new BusinessException("申请说明长度不能超过" + MAX_APPLY_REMARK_LENGTH + "个字符");
        }
    }

    private void fillConsumerInfo(LeaderApplicationDetailVo detail) {
        Long userId = detail.getUserId();
        if (userId == null) {
            return;
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            return;
        }
        LeaderApplicationDetailVo.ConsumerInfo info = new LeaderApplicationDetailVo.ConsumerInfo();
        info.setUserId(user.getId());
        info.setNickname(user.getNickname());
        info.setAvatar(user.getAvatar());
        info.setStatus(user.getStatus());
        info.setRegisterTime(user.getRegisterTime());
        info.setLastActiveTime(user.getLastActiveTime());
        // 手机号仅取脱敏值，不返回 openId / unionId 等敏感认证信息
        UserSensitiveInfo sensitiveInfo = userSensitiveInfoMapper.selectOne(
                new LambdaQueryWrapper<UserSensitiveInfo>()
                        .eq(UserSensitiveInfo::getUserId, userId)
                        .last("limit 1"));
        if (sensitiveInfo != null) {
            info.setPhone(maskPhone(sensitiveInfo.getPhone()));
        }
        detail.setConsumer(info);
    }

    private void fillApprovedInfo(LeaderApplicationDetailVo detail) {
        if (detail.getLeaderId() != null) {
            LeaderDetailVo leader = ddLeaderMapper.selectLeaderDetail(detail.getLeaderId());
            if (leader != null) {
                LeaderApplicationDetailVo.LeaderInfo leaderInfo = new LeaderApplicationDetailVo.LeaderInfo();
                leaderInfo.setLeaderId(leader.getId());
                leaderInfo.setLeaderName(leader.getLeaderName());
                leaderInfo.setPhone(leader.getPhone());
                leaderInfo.setUserName(leader.getUserName());
                leaderInfo.setStatus(leader.getStatus());
                detail.setApprovedLeader(leaderInfo);
            }
        }
        if (detail.getPickupPointId() != null) {
            PickupPointListVo point = ddPickupPointMapper.selectPickupPointDetail(detail.getPickupPointId());
            if (point != null) {
                LeaderApplicationDetailVo.PickupPointInfo pointInfo = new LeaderApplicationDetailVo.PickupPointInfo();
                pointInfo.setPickupPointId(point.getId());
                pointInfo.setPointCode(point.getPointCode());
                pointInfo.setPointName(point.getPointName());
                pointInfo.setProvince(point.getProvince());
                pointInfo.setCity(point.getCity());
                pointInfo.setDistrict(point.getDistrict());
                pointInfo.setAddress(point.getAddress());
                pointInfo.setFullAddress(point.getFullAddress());
                pointInfo.setContactName(point.getContactName());
                pointInfo.setContactPhone(point.getContactPhone());
                pointInfo.setBusinessHours(point.getBusinessHours());
                pointInfo.setStatus(point.getStatus());
                detail.setApprovedPickupPoint(pointInfo);
            }
        }
    }

    private String maskPhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            return null;
        }
        String value = phone.trim();
        if (value.length() < 7) {
            return "***";
        }
        return value.substring(0, 3) + "****" + value.substring(value.length() - 4);
    }

    private void requireText(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(message);
        }
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
