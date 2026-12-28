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
 *     <li>新增或变更负责人时，关联团长及后台账号（含有效团长角色）必须有效</li>
 *     <li>自提点存在未完成订单时禁止变更负责人；停用仅改状态，保留历史订单/核销/消费者关联数据</li>
 *     <li>普通新增/编辑接口不提供启停能力：新增默认启用，编辑不修改状态，启停统一走状态接口</li>
 *     <li>团长端只能按当前登录账号解析团长并维护本人自提点的联系方式</li>
 *     <li>消费者端只展示未删除、已启用且所属团长有效的自提点；已选自提点被停用后仅提示重新选择，不自动更换</li>
 * </ul>
 *
 * <p>并发与锁顺序约定：涉及团长与自提点的写操作统一按「dd_leader 行 → dd_pickup_point 行」顺序加锁；
 * 消费者选择自提点按「user 行 → dd_pickup_point 行」顺序加锁；所有校验均使用加锁后的最新数据。</p>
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

        // 统一锁顺序：先锁定团长行（与团长停用、自提点启停一致），再锁定自提点行
        DdLeader lockedLeader = ddLeaderMapper.lockById(leaderId);
        if (lockedLeader == null) {
            throw new BusinessException("负责人不存在或已删除");
        }
        Long operatorId = command.getOperatorId();

        if (creating) {
            // 新增自提点默认启用；启停统一通过状态接口处理，普通编辑接口不接受启停变更
            if (statusInput != null && statusInput != STATUS_ENABLED) {
                throw new BusinessException("新增自提点默认启用，启停请使用启用/停用操作");
            }
            // 关联团长及后台账号（含有效团长角色）必须有效（已持有团长行锁，基于最新数据校验）
            requireLeaderValid(lockedLeader);
            checkCodeUnique(pointCode, null);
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
            entity.setStatus(STATUS_ENABLED);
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

        // 编辑：在团长行锁之后锁定自提点行，读取最新状态/负责人
        DdPickupPoint existing = ddPickupPointMapper.lockById(command.getId());
        if (existing == null) {
            throw new BusinessException("自提点不存在或已删除");
        }
        // 普通编辑接口不得直接修改启停状态
        if (statusInput != null && !Objects.equals(statusInput, existing.getStatus())) {
            throw new BusinessException("自提点启停请通过启用/停用操作变更");
        }
        checkCodeUnique(pointCode, existing.getId());

        boolean leaderChanged = !Objects.equals(leaderId, existing.getLeaderId());
        if (leaderChanged) {
            long pendingOrders = ddPickupPointMapper.countPendingOrdersByPoint(existing.getId());
            if (pendingOrders > 0) {
                throw new BusinessException("该自提点存在未完成订单，不允许变更负责人");
            }
        }
        // 存在未完成订单的自提点不允许修改省、市、区及详细提货地址（已持有团长行→自提点行锁，与下单/编辑串行）
        // 历史订单继续保留下单时地址快照，不随自提点地址变更而修改
        boolean addressChanged = !Objects.equals(normalizeText(existing.getProvince()), province)
                || !Objects.equals(normalizeText(existing.getCity()), city)
                || !Objects.equals(normalizeText(existing.getDistrict()), district)
                || !Objects.equals(normalizeText(existing.getAddress()), address);
        if (addressChanged) {
            long pendingOrders = ddPickupPointMapper.countPendingOrdersByPoint(existing.getId());
            if (pendingOrders > 0) {
                throw new BusinessException("该自提点存在未完成订单，不允许修改提货地址（省、市、区及详细地址）");
            }
        }
        // 启用中的自提点或变更负责人时，关联团长及后台账号必须有效
        if (Objects.equals(existing.getStatus(), STATUS_ENABLED) || leaderChanged) {
            requireLeaderValid(lockedLeader);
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
        if (status == STATUS_ENABLED) {
            // 启用：统一锁顺序 团长行 -> 自提点行，与团长停用、自提点编辑保持串行
            DdPickupPoint snapshot = ddPickupPointMapper.selectById(command.getId());
            if (snapshot == null) {
                throw new BusinessException("自提点不存在或已删除");
            }
            DdLeader lockedLeader = ddLeaderMapper.lockById(snapshot.getLeaderId());
            if (lockedLeader == null) {
                throw new BusinessException("关联团长不存在或已删除，无法启用");
            }
            DdPickupPoint existing = ddPickupPointMapper.lockById(command.getId());
            if (existing == null) {
                throw new BusinessException("自提点不存在或已删除");
            }
            if (!Objects.equals(existing.getLeaderId(), snapshot.getLeaderId())) {
                // 加锁期间负责人被并发变更，需重新加载后重试，避免基于错误的团长锁校验
                throw new BusinessException("自提点信息已变更，请刷新页面后重试");
            }
            if (Objects.equals(existing.getStatus(), status)) {
                return true;
            }
            requireLeaderValid(lockedLeader);
            int rows = ddPickupPointMapper.update(null, Wrappers.<DdPickupPoint>lambdaUpdate()
                    .eq(DdPickupPoint::getId, existing.getId())
                    .set(DdPickupPoint::getStatus, status)
                    .set(DdPickupPoint::getUpdateBy, command.getOperatorId()));
            if (rows <= 0) {
                throw new BusinessException("自提点状态更新失败，请重试");
            }
            return true;
        }

        // 停用：仅锁定自提点行；停用不影响已有订单履约与历史数据
        DdPickupPoint existing = ddPickupPointMapper.lockById(command.getId());
        if (existing == null) {
            throw new BusinessException("自提点不存在或已删除");
        }
        if (Objects.equals(existing.getStatus(), status)) {
            return true;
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

        // 按当前登录后台账号解析有效团长，不信任前端传入的团长ID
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
        // 锁定自提点行并基于最新状态校验可用性，防止选中并发停用的自提点
        DdPickupPoint lockedPoint = ddPickupPointMapper.lockById(pickupPointId);
        if (lockedPoint == null) {
            throw new BusinessException("该自提点已停用或不可用，请重新选择");
        }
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

    private void checkCodeUnique(String pointCode, Long excludeId) {
        long activeCodeCount = ddPickupPointMapper.selectCount(Wrappers.<DdPickupPoint>lambdaQuery()
                .eq(DdPickupPoint::getPointCode, pointCode)
                .ne(excludeId != null, DdPickupPoint::getId, excludeId));
        if (activeCodeCount > 0) {
            throw new BusinessException("自提点编码已存在：" + pointCode);
        }
        if (ddPickupPointMapper.countByCodeIgnoreDelete(pointCode, excludeId) > 0) {
            throw new BusinessException("自提点编码已被已删除自提点占用，请更换编码");
        }
    }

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
     * 校验已加锁的团长有效：团长启用中，且关联后台账号未删除、状态正常并拥有有效的社区团长角色
     */
    private void requireLeaderValid(DdLeader lockedLeader) {
        if (lockedLeader == null || !Objects.equals(lockedLeader.getStatus(), STATUS_ENABLED)
                || ddLeaderMapper.countValidLeaderAccount(lockedLeader.getId()) <= 0) {
            throw new BusinessException("关联团长已停用或后台账号/角色无效，请选择有效团长");
        }
    }

    private String normalizeText(String value) {
        return value == null ? "" : value.trim();
    }
}
