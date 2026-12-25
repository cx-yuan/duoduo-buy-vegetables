package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.pickup.ConsumerPickupPointVo;
import com.ddmc.service.dto.pickup.LeaderPickupPointUpdateCommand;
import com.ddmc.service.dto.pickup.PickupPointListQuery;
import com.ddmc.service.dto.pickup.PickupPointListVo;
import com.ddmc.service.dto.pickup.PickupPointSaveCommand;
import com.ddmc.service.dto.pickup.PickupPointStatusCommand;
import com.ddmc.service.mapper.DdLeaderMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.mapper.DdUserPickupPointMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.model.DdUserPickupPoint;
import com.ddmc.service.model.User;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.service.IPickupPointManageService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 社区自提点管理服务实现（jsj-service）
 *
 * <p>业务规则：</p>
 * <ul>
 *     <li>自提点编码唯一（含已逻辑删除数据占用的编码）</li>
 *     <li>新增或启用自提点（以及变更负责人）时，关联团长及后台账号必须有效</li>
 *     <li>自提点存在未完成订单时禁止变更负责人；停用仅改状态，保留历史订单/核销/消费者关联数据</li>
 *     <li>团长端只能按当前登录账号解析团长并维护本人自提点的联系方式</li>
 *     <li>消费者端只展示未删除、已启用且所属团长有效的自提点；已选自提点被停用后仅提示重新选择，不自动更换</li>
 * </ul>
 */
@Service
@Slf4j
public class PickupPointManageServiceImpl implements IPickupPointManageService {

    /** 状态：停用 */
    private static final int STATUS_DISABLED = 0;
    /** 状态：启用 */
    private static final int STATUS_ENABLED = 1;
    /** 用户状态：正常 */
    private static final int USER_STATUS_NORMAL = 1;
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-Za-z0-9_-]+$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final int MAX_CODE_LENGTH = 64;
    private static final int MAX_NAME_LENGTH = 128;
    private static final int MAX_REGION_LENGTH = 64;
    private static final int MAX_ADDRESS_LENGTH = 255;
    private static final int MAX_CONTACT_NAME_LENGTH = 64;
    private static final int MAX_PHONE_LENGTH = 20;
    private static final int MAX_BUSINESS_HOURS_LENGTH = 128;

    @Resource
    private DdPickupPointMapper ddPickupPointMapper;
    @Resource
    private DdLeaderMapper ddLeaderMapper;
    @Resource
    private DdUserPickupPointMapper ddUserPickupPointMapper;
    @Resource
    private UserMapper userMapper;
    @Resource
    private ILeaderManageService leaderManageService;

    // ==================== 平台管理员（A08） ====================

    @Override
    public List<PickupPointListVo> selectPickupPointList(PickupPointListQuery query) {
        return ddPickupPointMapper.selectPickupPointList(query == null ? new PickupPointListQuery() : query);
    }

    @Override
    public PickupPointListVo selectPickupPointDetail(Long id) {
        if (id == null) {
            throw new BusinessException("自提点ID不能为空");
        }
        PickupPointListVo detail = ddPickupPointMapper.selectPickupPointDetail(id);
        if (detail == null) {
            throw new BusinessException("自提点不存在或已删除");
        }
        return detail;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long savePickupPoint(PickupPointSaveCommand command) {
        if (command == null) {
            throw new BusinessException("自提点信息不能为空");
        }
        boolean creating = command.getId() == null;
        String pointCode = normalizeText(command.getPointCode());
        String pointName = normalizeText(command.getPointName());
        String province = normalizeText(command.getProvince());
        String city = normalizeText(command.getCity());
        String district = normalizeText(command.getDistrict());
        String address = normalizeText(command.getAddress());
        String contactName = normalizeText(command.getContactName());
        String contactPhone = normalizeText(command.getContactPhone());
        String businessHours = normalizeText(command.getBusinessHours());
        Long leaderId = command.getLeaderId();
        Integer statusInput = command.getStatus();

        validateFields(pointCode, pointName, province, city, district, address, contactName, contactPhone, businessHours);
        if (leaderId == null) {
            throw new BusinessException("负责人不能为空");
        }
        if (statusInput != null && statusInput != STATUS_DISABLED && statusInput != STATUS_ENABLED) {
            throw new BusinessException("自提点状态不合法");
        }

        // 自提点编码唯一（含已逻辑删除数据占用的编码）
        long activeCodeCount = ddPickupPointMapper.selectCount(Wrappers.<DdPickupPoint>lambdaQuery()
                .eq(DdPickupPoint::getPointCode, pointCode)
                .ne(!creating, DdPickupPoint::getId, command.getId()));
        if (activeCodeCount > 0) {
            throw new BusinessException("自提点编码已存在：" + pointCode);
        }
        if (ddPickupPointMapper.countByCodeIgnoreDelete(pointCode, creating ? null : command.getId()) > 0) {
            throw new BusinessException("自提点编码已被已删除自提点占用，请更换编码");
        }

        Long operatorId = command.getOperatorId();
        if (creating) {
            // 新增时关联团长及后台账号必须有效
            requireLeaderAccountValid(leaderId);
            DdPickupPoint entity = new DdPickupPoint();
            entity.setLeaderId(leaderId);
            entity.setPointCode(pointCode);
            entity.setPointName(pointName);
            entity.setProvince(province);
            entity.setCity(city);
            entity.setDistrict(district);
            entity.setAddress(address);
            entity.setContactName(contactName);
            entity.setContactPhone(contactPhone);
            entity.setBusinessHours(StringUtils.hasText(businessHours) ? businessHours : null);
            entity.setStatus(statusInput == null ? STATUS_ENABLED : statusInput);
            entity.setIsDelete(0);
            entity.setCreateBy(operatorId);
            entity.setUpdateBy(operatorId);
            try {
                int rows = ddPickupPointMapper.insert(entity);
                if (rows <= 0 || entity.getId() == null) {
                    throw new BusinessException("自提点创建失败，请重试");
                }
            } catch (DuplicateKeyException e) {
                log.warn("新增自提点触发唯一约束冲突, pointCode={}", pointCode, e);
                throw new BusinessException("自提点编码已存在：" + pointCode);
            }
            return entity.getId();
        }

        DdPickupPoint existing = ddPickupPointMapper.lockById(command.getId());
        if (existing == null) {
            throw new BusinessException("自提点不存在或已删除");
        }
        int finalStatus = statusInput == null
                ? (existing.getStatus() == null ? STATUS_ENABLED : existing.getStatus())
                : statusInput;
        boolean leaderChanged = !Objects.equals(leaderId, existing.getLeaderId());
        DdLeader leader = ddLeaderMapper.selectById(leaderId);
        if (leader == null) {
            throw new BusinessException("负责人不存在或已删除");
        }
        if (leaderChanged) {
            long pendingOrders = ddPickupPointMapper.countPendingOrdersByPoint(existing.getId());
            if (pendingOrders > 0) {
                throw new BusinessException("该自提点存在未完成订单，不允许变更负责人");
            }
        }
        // 启用自提点或变更负责人时，关联团长及后台账号必须有效
        if (finalStatus == STATUS_ENABLED || leaderChanged) {
            requireLeaderAccountValid(leaderId);
        }
        try {
            int rows = ddPickupPointMapper.update(null, Wrappers.<DdPickupPoint>lambdaUpdate()
                    .eq(DdPickupPoint::getId, existing.getId())
                    .set(DdPickupPoint::getLeaderId, leaderId)
                    .set(DdPickupPoint::getPointCode, pointCode)
                    .set(DdPickupPoint::getPointName, pointName)
                    .set(DdPickupPoint::getProvince, province)
                    .set(DdPickupPoint::getCity, city)
                    .set(DdPickupPoint::getDistrict, district)
                    .set(DdPickupPoint::getAddress, address)
                    .set(DdPickupPoint::getContactName, contactName)
                    .set(DdPickupPoint::getContactPhone, contactPhone)
                    .set(DdPickupPoint::getBusinessHours, StringUtils.hasText(businessHours) ? businessHours : null)
                    .set(DdPickupPoint::getStatus, finalStatus)
                    .set(DdPickupPoint::getUpdateBy, operatorId));
            if (rows <= 0) {
                throw new BusinessException("自提点信息更新失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            log.warn("修改自提点触发唯一约束冲突, id={}, pointCode={}", existing.getId(), pointCode, e);
            throw new BusinessException("自提点编码已存在：" + pointCode);
        }
        return existing.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeStatus(PickupPointStatusCommand command) {
        if (command == null || command.getId() == null) {
            throw new BusinessException("自提点ID不能为空");
        }
        Integer status = command.getStatus();
        if (status == null || (status != STATUS_DISABLED && status != STATUS_ENABLED)) {
            throw new BusinessException("自提点状态不合法");
        }
        DdPickupPoint existing = ddPickupPointMapper.lockById(command.getId());
        if (existing == null) {
            throw new BusinessException("自提点不存在或已删除");
        }
        if (Objects.equals(existing.getStatus(), status)) {
            return true;
        }
        if (status == STATUS_ENABLED) {
            // 启用自提点时，关联团长及后台账号必须有效
            requireLeaderAccountValid(existing.getLeaderId());
        }
        int rows = ddPickupPointMapper.update(null, Wrappers.<DdPickupPoint>lambdaUpdate()
                .eq(DdPickupPoint::getId, existing.getId())
                .set(DdPickupPoint::getStatus, status)
                .set(DdPickupPoint::getUpdateBy, command.getOperatorId()));
        if (rows <= 0) {
            throw new BusinessException("自提点状态更新失败，请重试");
        }
        return true;
    }

    // ==================== 社区团长（L02） ====================

    @Override
    public List<PickupPointListVo> selectLeaderPickupPoints(Long sysUserId) {
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        return ddPickupPointMapper.selectLeaderPickupPoints(leader.getId());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateLeaderPickupPoint(LeaderPickupPointUpdateCommand command) {
        if (command == null || command.getPickupPointId() == null) {
            throw new BusinessException("自提点ID不能为空");
        }
        String contactName = normalizeText(command.getContactName());
        String contactPhone = normalizeText(command.getContactPhone());
        String businessHours = normalizeText(command.getBusinessHours());
        if (!StringUtils.hasText(contactName)) {
            throw new BusinessException("联系人不能为空");
        }
        if (contactName.length() > MAX_CONTACT_NAME_LENGTH) {
            throw new BusinessException("联系人长度不能超过" + MAX_CONTACT_NAME_LENGTH + "个字符");
        }
        validatePhone(contactPhone);
        if (businessHours.length() > MAX_BUSINESS_HOURS_LENGTH) {
            throw new BusinessException("营业时间长度不能超过" + MAX_BUSINESS_HOURS_LENGTH + "个字符");
        }

        // 按当前登录后台账号解析团长，不信任前端传入的团长ID
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(command.getOperatorId());
        DdPickupPoint point = ddPickupPointMapper.lockById(command.getPickupPointId());
        if (point == null || !Objects.equals(point.getLeaderId(), leader.getId())) {
            throw new BusinessException("自提点不存在或无权操作");
        }
        // 仅允许修改联系人、联系电话、营业时间
        int rows = ddPickupPointMapper.update(null, Wrappers.<DdPickupPoint>lambdaUpdate()
                .eq(DdPickupPoint::getId, point.getId())
                .set(DdPickupPoint::getContactName, contactName)
                .set(DdPickupPoint::getContactPhone, contactPhone)
                .set(DdPickupPoint::getBusinessHours, StringUtils.hasText(businessHours) ? businessHours : null)
                .set(DdPickupPoint::getUpdateBy, command.getOperatorId()));
        if (rows <= 0) {
            throw new BusinessException("自提点信息更新失败，请重试");
        }
        return true;
    }

    // ==================== 消费者（C02） ====================

    @Override
    public List<ConsumerPickupPointVo> selectAvailablePickupPoints(Long userId, String keyword) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        String kw = keyword == null ? null : keyword.trim();
        return ddPickupPointMapper.selectAvailablePickupPoints(StringUtils.hasText(kw) ? kw : null, userId);
    }

    @Override
    public ConsumerPickupPointVo selectCurrentPickupPoint(Long userId) {
        if (userId == null) {
            return null;
        }
        DdUserPickupPoint current = ddUserPickupPointMapper.selectOne(
                new LambdaQueryWrapper<DdUserPickupPoint>()
                        .eq(DdUserPickupPoint::getUserId, userId)
                        .last("limit 1"));
        if (current == null || current.getPickupPointId() == null) {
            return null;
        }
        return ddPickupPointMapper.selectConsumerPickupPoint(current.getPickupPointId(), userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean selectPickupPoint(Long userId, Long pickupPointId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        if (pickupPointId == null) {
            throw new BusinessException("请选择自提点");
        }
        // 锁定用户行，串行化同一用户的并发选择，保证仅一条有效常用自提点记录
        User user = userMapper.lockById(userId);
        if (user == null) {
            throw new BusinessException("用户不存在或已删除");
        }
        if (!Objects.equals(user.getStatus(), USER_STATUS_NORMAL)) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        // 保存时再次校验自提点是否可用（未删除、已启用且所属团长有效）
        requireAvailablePickupPoint(pickupPointId);

        DdUserPickupPoint existing = ddUserPickupPointMapper.lockByUserId(userId);
        if (existing != null) {
            if (Objects.equals(existing.getPickupPointId(), pickupPointId)) {
                return true;
            }
            int rows = ddUserPickupPointMapper.update(null, Wrappers.<DdUserPickupPoint>lambdaUpdate()
                    .eq(DdUserPickupPoint::getId, existing.getId())
                    .set(DdUserPickupPoint::getPickupPointId, pickupPointId)
                    .set(DdUserPickupPoint::getUpdateBy, userId));
            if (rows <= 0) {
                throw new BusinessException("保存常用自提点失败，请重试");
            }
            return true;
        }

        DdUserPickupPoint record = new DdUserPickupPoint();
        record.setUserId(userId);
        record.setPickupPointId(pickupPointId);
        record.setIsDelete(0);
        record.setCreateBy(userId);
        record.setUpdateBy(userId);
        try {
            int rows = ddUserPickupPointMapper.insert(record);
            if (rows <= 0) {
                throw new BusinessException("保存常用自提点失败，请重试");
            }
        } catch (DuplicateKeyException e) {
            // 并发首次选择由唯一索引 uk_user_pickup_point_user 兜底，回退为更新
            int rows = ddUserPickupPointMapper.update(null, Wrappers.<DdUserPickupPoint>lambdaUpdate()
                    .eq(DdUserPickupPoint::getUserId, userId)
                    .set(DdUserPickupPoint::getPickupPointId, pickupPointId)
                    .set(DdUserPickupPoint::getUpdateBy, userId));
            if (rows <= 0) {
                throw new BusinessException("保存常用自提点失败，请重试");
            }
        }
        return true;
    }

    @Override
    public DdPickupPoint requireAvailablePickupPoint(Long pickupPointId) {
        if (pickupPointId == null) {
            throw new BusinessException("自提点不能为空");
        }
        if (ddPickupPointMapper.countAvailableById(pickupPointId) <= 0) {
            throw new BusinessException("该自提点已停用或不可用，请重新选择");
        }
        DdPickupPoint point = ddPickupPointMapper.selectById(pickupPointId);
        if (point == null) {
            throw new BusinessException("该自提点已停用或不可用，请重新选择");
        }
        return point;
    }

    // ==================== 内部校验 ====================

    private void validateFields(String pointCode, String pointName, String province, String city, String district,
                                String address, String contactName, String contactPhone, String businessHours) {
        if (!StringUtils.hasText(pointCode)) {
            throw new BusinessException("自提点编码不能为空");
        }
        if (pointCode.length() > MAX_CODE_LENGTH) {
            throw new BusinessException("自提点编码长度不能超过" + MAX_CODE_LENGTH + "个字符");
        }
        if (!CODE_PATTERN.matcher(pointCode).matches()) {
            throw new BusinessException("自提点编码只能包含字母、数字、下划线和中划线");
        }
        if (!StringUtils.hasText(pointName)) {
            throw new BusinessException("自提点名称不能为空");
        }
        if (pointName.length() > MAX_NAME_LENGTH) {
            throw new BusinessException("自提点名称长度不能超过" + MAX_NAME_LENGTH + "个字符");
        }
        if (!StringUtils.hasText(province) || !StringUtils.hasText(city) || !StringUtils.hasText(district)) {
            throw new BusinessException("省、市、区县不能为空");
        }
        if (province.length() > MAX_REGION_LENGTH || city.length() > MAX_REGION_LENGTH
                || district.length() > MAX_REGION_LENGTH) {
            throw new BusinessException("省、市、区县长度不能超过" + MAX_REGION_LENGTH + "个字符");
        }
        if (!StringUtils.hasText(address)) {
            throw new BusinessException("详细地址不能为空");
        }
        if (address.length() > MAX_ADDRESS_LENGTH) {
            throw new BusinessException("详细地址长度不能超过" + MAX_ADDRESS_LENGTH + "个字符");
        }
        if (!StringUtils.hasText(contactName)) {
            throw new BusinessException("联系人不能为空");
        }
        if (contactName.length() > MAX_CONTACT_NAME_LENGTH) {
            throw new BusinessException("联系人长度不能超过" + MAX_CONTACT_NAME_LENGTH + "个字符");
        }
        validatePhone(contactPhone);
        if (businessHours.length() > MAX_BUSINESS_HOURS_LENGTH) {
            throw new BusinessException("营业时间长度不能超过" + MAX_BUSINESS_HOURS_LENGTH + "个字符");
        }
    }

    private void validatePhone(String phone) {
        if (!StringUtils.hasText(phone)) {
            throw new BusinessException("联系电话不能为空");
        }
        if (phone.length() > MAX_PHONE_LENGTH || !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("联系电话格式不正确");
        }
    }

    /**
     * 校验团长及关联后台账号有效（未删除、团长启用、账号未删除且状态正常）
     */
    private void requireLeaderAccountValid(Long leaderId) {
        if (leaderId == null || ddLeaderMapper.countValidLeaderAccount(leaderId) <= 0) {
            throw new BusinessException("关联团长已停用或后台账号无效，请选择有效团长");
        }
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
