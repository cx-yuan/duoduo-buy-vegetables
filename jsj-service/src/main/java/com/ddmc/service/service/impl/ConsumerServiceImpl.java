package com.ddmc.service.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.dto.consumer.ConsumerDetailVo;
import com.ddmc.service.dto.consumer.ConsumerListQuery;
import com.ddmc.service.dto.consumer.ConsumerListVo;
import com.ddmc.service.dto.consumer.ConsumerStatusCommand;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.mapper.DdUserPickupPointMapper;
import com.ddmc.service.mapper.UserLoginSessionMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.model.DdUserPickupPoint;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserLoginSession;
import com.ddmc.service.model.UserSensitiveInfo;
import com.ddmc.service.redis.RedisCache;
import com.ddmc.service.service.IConsumerService;
import com.ddmc.service.support.UserTokenCacheKeys;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 消费者管理服务实现（jsj-service）
 *
 * <p>复用移动端用户体系（user / user_sensitive_info / user_login_session），不写入 sys_user。</p>
 * <p>账号启停约定：</p>
 * <ul>
 *     <li>仅更新 user.status（0禁用 1正常），不删除消费者及其关联业务数据</li>
 *     <li>停用时同步将有效登录会话置为失效并清理对应 Redis Token，禁用后旧 Token 不会因重新启用而恢复有效</li>
 *     <li>启停前先锁定用户行，与登录签发Token串行，避免停用过程中再次签发有效Token</li>
 * </ul>
 */
@Service
@Slf4j
public class ConsumerServiceImpl implements IConsumerService {

    /** 账号状态：禁用 */
    private static final int STATUS_DISABLED = 0;
    /** 账号状态：正常 */
    private static final int STATUS_ENABLED = 1;
    /** 会话状态：有效 */
    private static final int SESSION_STATUS_ACTIVE = 1;

    @Resource
    private UserMapper userMapper;
    @Resource
    private UserSensitiveInfoMapper userSensitiveInfoMapper;
    @Resource
    private UserLoginSessionMapper userLoginSessionMapper;
    @Resource
    private DdUserPickupPointMapper ddUserPickupPointMapper;
    @Resource
    private DdPickupPointMapper ddPickupPointMapper;
    // 显式按 Bean 名注入：避免与管理端同名 Bean（com.ddmc.common.core.redis.RedisCache）冲突
    @Resource(name = "jsjServiceRedisCache")
    private RedisCache redisCache;

    @Override
    public List<ConsumerListVo> selectConsumerList(ConsumerListQuery query) {
        List<ConsumerListVo> list = userMapper.selectConsumerList(query == null ? new ConsumerListQuery() : query);
        if (list == null) {
            return new ArrayList<>();
        }
        for (ConsumerListVo vo : list) {
            vo.setPhone(maskPhone(vo.getPhone()));
        }
        return list;
    }

    @Override
    public ConsumerDetailVo selectConsumerDetail(Long userId) {
        if (userId == null) {
            throw new BusinessException("用户ID不能为空");
        }
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException("消费者不存在或已删除");
        }
        ConsumerDetailVo vo = new ConsumerDetailVo();
        vo.setId(user.getId());
        vo.setAvatar(user.getAvatar());
        vo.setNickname(user.getNickname());
        vo.setBio(user.getBio());
        vo.setSourceType(user.getSourceType());
        vo.setRegisterTime(user.getRegisterTime());
        vo.setLastActiveTime(user.getLastActiveTime());
        vo.setStatus(user.getStatus() == null ? STATUS_ENABLED : user.getStatus());

        // 仅取手机号并脱敏；不返回 openId / unionId 等敏感认证信息
        UserSensitiveInfo sensitiveInfo = userSensitiveInfoMapper.selectOne(
                new LambdaQueryWrapper<UserSensitiveInfo>()
                        .eq(UserSensitiveInfo::getUserId, userId)
                        .last("limit 1"));
        if (sensitiveInfo != null) {
            vo.setPhone(maskPhone(sensitiveInfo.getPhone()));
        }

        // 常用自提点：已配置则展示，未配置保持为空（不生成虚假数据）
        DdUserPickupPoint userPickupPoint = ddUserPickupPointMapper.selectOne(
                new LambdaQueryWrapper<DdUserPickupPoint>()
                        .eq(DdUserPickupPoint::getUserId, userId)
                        .last("limit 1"));
        if (userPickupPoint != null && userPickupPoint.getPickupPointId() != null) {
            DdPickupPoint point = ddPickupPointMapper.selectById(userPickupPoint.getPickupPointId());
            if (point != null) {
                ConsumerDetailVo.PickupPointVo pointVo = new ConsumerDetailVo.PickupPointVo();
                pointVo.setPickupPointId(point.getId());
                pointVo.setPointCode(point.getPointCode());
                pointVo.setPointName(point.getPointName());
                pointVo.setProvince(point.getProvince());
                pointVo.setCity(point.getCity());
                pointVo.setDistrict(point.getDistrict());
                pointVo.setAddress(point.getAddress());
                pointVo.setContactName(point.getContactName());
                pointVo.setContactPhone(point.getContactPhone());
                pointVo.setBusinessHours(point.getBusinessHours());
                pointVo.setStatus(point.getStatus());
                vo.setPickupPoint(pointVo);
            }
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeStatus(ConsumerStatusCommand command) {
        if (command == null) {
            throw new BusinessException("参数不能为空");
        }
        Long userId = command.getUserId();
        Integer status = command.getStatus();
        if (userId == null) {
            throw new BusinessException("消费者ID不能为空");
        }
        if (status == null || (status != STATUS_DISABLED && status != STATUS_ENABLED)) {
            throw new BusinessException("账号状态不合法");
        }
        // 锁定用户行：与登录签发Token使用同一把锁，避免停用过程中再次签发有效Token
        User user = userMapper.lockById(userId);
        if (user == null) {
            throw new BusinessException("消费者不存在或已删除");
        }
        int currentStatus = user.getStatus() == null ? STATUS_ENABLED : user.getStatus();
        if (currentStatus == status) {
            return true;
        }
        // 仅更新状态字段，禁止使用前端数据覆盖整个用户实体
        int statusUpdated = userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getStatus, status)
                .set(User::getUpdateTime, LocalDateTime.now()));
        if (statusUpdated <= 0) {
            throw new BusinessException("账号状态更新失败，请重试");
        }

        if (status == STATUS_DISABLED) {
            // 停用：使已有登录会话失效并清理对应 Token 缓存
            invalidateUserSessions(userId);
        }
        log.info("[consumer-status] userId={} status={} operatorId={}", userId, status, command.getOperatorId());
        return true;
    }

    /**
     * 失效用户所有有效登录会话，并尽力清理对应的 Redis Token（禁用后旧 Token 不可再使用，重新启用也不会恢复）
     */
    private void invalidateUserSessions(Long userId) {
        List<UserLoginSession> activeSessions = userLoginSessionMapper.selectList(
                new LambdaQueryWrapper<UserLoginSession>()
                        .eq(UserLoginSession::getUserId, userId)
                        .eq(UserLoginSession::getStatus, SESSION_STATUS_ACTIVE));
        if (activeSessions == null || activeSessions.isEmpty()) {
            return;
        }
        int sessionUpdated = userLoginSessionMapper.update(null, Wrappers.<UserLoginSession>lambdaUpdate()
                .eq(UserLoginSession::getUserId, userId)
                .eq(UserLoginSession::getStatus, SESSION_STATUS_ACTIVE)
                .set(UserLoginSession::getStatus, 0)
                .set(UserLoginSession::getUpdateTime, LocalDateTime.now()));
        if (sessionUpdated <= 0) {
            // 会话失效失败必须抛出异常，与账号状态更新同事务整体回滚
            throw new BusinessException("登录会话失效处理失败，请重试");
        }

        List<String> keys = new ArrayList<>();
        for (UserLoginSession session : activeSessions) {
            if (StringUtils.hasText(session.getToken())) {
                keys.add(UserTokenCacheKeys.tokenKey(session.getToken()));
            }
        }
        if (keys.isEmpty()) {
            return;
        }
        try {
            redisCache.deleteObjects(keys);
        } catch (Exception e) {
            // Token 缓存清理为尽力而为：Token 校验以数据库会话与账号状态为准，残留缓存不会放行禁用账号
            log.warn("[consumer-status] 清理 Redis Token 缓存失败 userId={}: {}", userId, e.getMessage());
        }
    }

    /**
     * 手机号脱敏：保留前3位与后4位
     */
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
}
