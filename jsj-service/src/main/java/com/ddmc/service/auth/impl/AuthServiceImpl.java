package com.ddmc.service.auth.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.auth.AuthService;
import com.ddmc.service.auth.UserProfileService;
import com.ddmc.service.dto.auth.LoginResult;
import com.ddmc.service.dto.auth.PhoneLoginCommand;
import com.ddmc.service.dto.auth.UserProfileDto;
import com.ddmc.service.dto.auth.WxLoginCommand;
import com.ddmc.service.mapper.UserLoginSessionMapper;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserLoginSession;
import com.ddmc.service.model.UserSensitiveInfo;
import com.ddmc.service.redis.RedisCache;
import com.ddmc.service.support.AuthTokenSupport;
import com.ddmc.service.support.ImSessionSupport;
import com.ddmc.service.support.UserTokenCacheKeys;
import com.ddmc.service.support.WeChatLoginSupport;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * 认证业务实现
 *
 * <p>会话与账号状态约定：</p>
 * <ul>
 *     <li>登录签发 Token 时同步写入 user_login_session（有效期与 Redis Token 一致，默认 30 天）</li>
 *     <li>Token 校验以数据库会话为权威依据，并校验账号未删除且状态正常，不因 Redis 缓存命中而跳过</li>
 *     <li>账号被禁用时：会话置为失效 + 清理 Redis Token，禁用后旧 Token 不会因重新启用而恢复有效</li>
 * </ul>
 */
@Slf4j
@Service
@ConditionalOnBean({AuthTokenSupport.class, WeChatLoginSupport.class, ImSessionSupport.class})
public class AuthServiceImpl implements AuthService {

    /** Token / 登录会话有效期（天），需与 jsj-mini TokenCacheKey 的过期时间保持一致 */
    private static final long TOKEN_EXPIRE_DAYS = 30;
    /** 账号状态：正常 */
    private static final int USER_STATUS_NORMAL = 1;
    /** 会话状态：有效 */
    private static final int SESSION_STATUS_ACTIVE = 1;
    /** 验证码安全随机数生成器（不可预测，不使用 ThreadLocalRandom） */
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    @Resource
    private UserMapper userMapper;

    @Resource
    private UserSensitiveInfoMapper sensitiveInfoMapper;

    @Resource
    private UserLoginSessionMapper loginSessionMapper;

    @Resource
    private WeChatLoginSupport weChatLoginSupport;

    @Resource
    private AuthTokenSupport authTokenSupport;

    @Resource
    private ImSessionSupport imSessionSupport;

    @Resource
    private NewUserRegistrar newUserRegistrar;

    @Resource
    private UserProfileService userProfileService;

    // 显式按 Bean 名注入：避免与管理端同名 Bean（com.ddmc.common.core.redis.RedisCache）冲突
    @Resource(name = "jsjServiceRedisCache")
    private RedisCache redisCache;

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public LoginResult wxLogin(WxLoginCommand command) {
        WeChatLoginSupport.WeChatSession wx = weChatLoginSupport.getSessionByCode(command.getCode());
        String openId = wx.openId();
        String unionId = wx.unionId();
        log.info("[wx-login] code2Session 完成 openId={} unionId.present={}", openId, unionId != null);

        User user = findOrCreateByOpenId(openId, unionId, command.getNickname(), command.getAvatar());
        String token = issueToken(user.getId(), command.getDeviceType(), command.getClientIp());
        log.info("[wx-login] 登录成功 userId={}", user.getId());
        return toLoginResult(token, user);
    }

    @Override
    public void sendPhoneCode(String phone) {
        // 当前未接入真实短信服务：仅开发环境（dev/local profile）允许日志调试模式；
        // 非开发环境明确提示服务不可用，不假装发送成功，不在接口响应中返回验证码，也不设置万能验证码
        if (!authTokenSupport.isDevProfile()) {
            log.warn("[sendPhoneCode] 非开发环境未配置短信服务，拒绝发送验证码 phone={}", desensitizePhone(phone));
            throw new BusinessException("短信服务暂不可用，请稍后重试");
        }
        if (!authTokenSupport.tryAcquireSmsSendLimit(phone)) {
            throw new BusinessException("验证码发送过于频繁，请稍后再试");
        }
        String code = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        authTokenSupport.storeSmsCode(phone, code);
        log.info("[sendPhoneCode][dev] 开发环境验证码日志模式，手机号 {} 验证码: {}", desensitizePhone(phone), code);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public LoginResult phoneLogin(PhoneLoginCommand command) {
        String phone = command.getPhone();
        String expected = authTokenSupport.consumeSmsCode(phone);
        if (!StringUtils.hasText(expected)) {
            throw new BusinessException("验证码已过期或已使用，请重新获取");
        }
        String inputCode = command.getCode() == null ? "" : command.getCode();
        if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), inputCode.getBytes(StandardCharsets.UTF_8))) {
            throw new BusinessException("验证码错误");
        }

        User user = findOrCreateByPhone(phone);
        String token = issueToken(user.getId(), command.getDeviceType(), command.getClientIp());
        log.info("[phone-login] 登录成功 userId={}", user.getId());
        return toLoginResult(token, user);
    }

    @Override
    public UserProfileDto getCurrentUser(Long userId) {
        // 统一由个人资料服务读取（含脱敏手机号与个人简介），并校验账号存在/未删除/状态正常
        return userProfileService.getProfile(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void logout(String token) {
        if (!StringUtils.hasText(token)) {
            return;
        }
        UserLoginSession session = findActiveSession(token);
        Long userId = null;
        if (session != null) {
            userId = session.getUserId();
            invalidateSession(session);
        }
        // 清理 Redis Token 缓存（兼容历史上仅存在于 Redis 的旧 Token）
        Object redisUserId = authTokenSupport.removeTokenAndGetUserId(token);
        if (userId == null && redisUserId != null) {
            userId = Long.valueOf(redisUserId.toString());
        }
        if (userId != null) {
            // 仅断开使用该 Token 建立的连接，避免旧 Token 退出误关同一用户重新登录后的有效连接
            imSessionSupport.disconnectByToken(userId, token);
            log.info("[logout] 已断开使用该 Token 的 WebSocket 连接 userId={}", userId);
        }
        log.info("[logout] token 已清除");
    }

    @Override
    public Long findActiveUserIdByToken(String token) {
        return resolveActiveUserId(token);
    }

    @Override
    public Long resolveActiveUserId(String token) {
        if (!StringUtils.hasText(token)) {
            return null;
        }
        // 以数据库会话为权威依据（不因 Redis 命中而跳过状态校验）
        UserLoginSession session = findActiveSession(token);
        if (session == null) {
            // 会话不存在（含仅存在于 Redis 的历史旧 Token）：清理残留 Token，要求重新登录
            evictRedisToken(token);
            return null;
        }
        if (session.getExpireTime() == null || !session.getExpireTime().isAfter(LocalDateTime.now())) {
            // 会话已过期：失效会话、清理 Token 缓存并断开该用户的 WebSocket 连接
            invalidateSession(session);
            evictRedisToken(token);
            imSessionSupport.disconnectByToken(session.getUserId(), token);
            return null;
        }
        User user = userMapper.selectById(session.getUserId());
        if (user == null || Integer.valueOf(1).equals(user.getIsDelete())
                || !Integer.valueOf(USER_STATUS_NORMAL).equals(user.getStatus())) {
            // 账号已删除或被禁用：立即失效会话、清理 Token 缓存并断开 WebSocket 连接
            invalidateSession(session);
            evictRedisToken(token);
            imSessionSupport.disconnectByToken(session.getUserId(), token);
            return null;
        }
        return session.getUserId();
    }

    private UserLoginSession findActiveSession(String token) {
        return loginSessionMapper.selectOne(
                new LambdaQueryWrapper<UserLoginSession>()
                        .eq(UserLoginSession::getToken, token)
                        .eq(UserLoginSession::getStatus, SESSION_STATUS_ACTIVE)
                        .eq(UserLoginSession::getIsDelete, 0)
                        .last("limit 1"));
    }

    private void invalidateSession(UserLoginSession session) {
        loginSessionMapper.update(null, Wrappers.<UserLoginSession>lambdaUpdate()
                .eq(UserLoginSession::getId, session.getId())
                .eq(UserLoginSession::getStatus, SESSION_STATUS_ACTIVE)
                .set(UserLoginSession::getStatus, 0)
                .set(UserLoginSession::getUpdateTime, LocalDateTime.now()));
    }

    private void evictRedisToken(String token) {
        try {
            redisCache.deleteObject(UserTokenCacheKeys.tokenKey(token));
        } catch (Exception e) {
            // Token 清理为尽力而为，授权判定已基于数据库会话与账号状态完成
            log.warn("[token-evict] 清理 Redis Token 缓存失败: {}", e.getMessage());
        }
    }

    private User findOrCreateByOpenId(String openId, String unionId, String nickname, String avatar) {
        UserSensitiveInfo sensitiveInfo = selectSensitiveByOpenId(openId);
        if (sensitiveInfo != null) {
            return reuseExistingUser(sensitiveInfo, unionId);
        }

        String lockKey = "openId:" + openId;
        String lockToken = authTokenSupport.tryAcquireNewUserLock(lockKey);
        if (lockToken == null) {
            throw new BusinessException("登录处理中，请稍后重试");
        }
        try {
            sensitiveInfo = selectSensitiveByOpenId(openId);
            if (sensitiveInfo != null) {
                return reuseExistingUser(sensitiveInfo, unionId);
            }
            try {
                log.info("[wx-login] 新用户注册 openId={}", openId);
                // 独立事务写入 user + user_sensitive_info，异常时整体回滚，避免孤立用户
                return newUserRegistrar.registerByOpenId(openId, unionId, nickname, avatar);
            } catch (DuplicateKeyException e) {
                sensitiveInfo = selectSensitiveByOpenId(openId);
                if (sensitiveInfo != null) {
                    return reuseExistingUser(sensitiveInfo, unionId);
                }
                throw e;
            }
        } finally {
            authTokenSupport.releaseNewUserLock(lockKey, lockToken);
        }
    }

    private User findOrCreateByPhone(String phone) {
        UserSensitiveInfo sensitiveInfo = selectSensitiveByPhone(phone);
        if (sensitiveInfo != null) {
            return loadActiveUser(sensitiveInfo.getUserId());
        }

        String lockKey = "phone:" + phone;
        String lockToken = authTokenSupport.tryAcquireNewUserLock(lockKey);
        if (lockToken == null) {
            throw new BusinessException("登录处理中，请稍后重试");
        }
        try {
            sensitiveInfo = selectSensitiveByPhone(phone);
            if (sensitiveInfo != null) {
                return loadActiveUser(sensitiveInfo.getUserId());
            }
            try {
                log.info("[phone-login] 新用户注册 phone={}", desensitizePhone(phone));
                // 独立事务写入 user + user_sensitive_info；唯一约束冲突时整体回滚，不留下孤立用户或重复敏感信息
                return newUserRegistrar.registerByPhone(phone);
            } catch (DuplicateKeyException e) {
                log.warn("[phone-login] 并发注册触发手机号唯一约束，回读已存在账号 phone={}", desensitizePhone(phone));
                sensitiveInfo = selectSensitiveByPhone(phone);
                if (sensitiveInfo != null) {
                    return loadActiveUser(sensitiveInfo.getUserId());
                }
                throw new BusinessException("登录处理中，请稍后重试");
            }
        } finally {
            authTokenSupport.releaseNewUserLock(lockKey, lockToken);
        }
    }

    private UserSensitiveInfo selectSensitiveByOpenId(String openId) {
        return sensitiveInfoMapper.selectOne(
                new LambdaQueryWrapper<UserSensitiveInfo>()
                        .eq(UserSensitiveInfo::getOpenId, openId)
                        .last("limit 1"));
    }

    private UserSensitiveInfo selectSensitiveByPhone(String phone) {
        return sensitiveInfoMapper.selectOne(
                new LambdaQueryWrapper<UserSensitiveInfo>()
                        .eq(UserSensitiveInfo::getPhone, phone)
                        .last("limit 1"));
    }

    private User reuseExistingUser(UserSensitiveInfo sensitiveInfo, String unionId) {
        User user = loadActiveUser(sensitiveInfo.getUserId());
        if (StringUtils.hasText(unionId) && !StringUtils.hasText(sensitiveInfo.getUnionId())) {
            sensitiveInfo.setUnionId(unionId);
            sensitiveInfoMapper.updateById(sensitiveInfo);
        }
        return user;
    }

    /**
     * 校验用户存在、未删除且账号状态正常（已禁用用户不得登录）
     */
    private User loadActiveUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || Integer.valueOf(1).equals(user.getIsDelete())) {
            throw new BusinessException("账号异常，请联系客服");
        }
        if (!Integer.valueOf(USER_STATUS_NORMAL).equals(user.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        return user;
    }

    /**
     * 签发 Token：先锁定用户行并校验账号状态（与账号停用操作串行，避免停用过程中再次签发有效 Token），
     * 同步写入 user_login_session（有效期与 Redis Token 一致）。
     */
    private String issueToken(Long userId, String deviceType, String clientIp) {
        User locked = userMapper.lockById(userId);
        if (locked == null || Integer.valueOf(1).equals(locked.getIsDelete())) {
            throw new BusinessException("账号异常，请联系客服");
        }
        if (!Integer.valueOf(USER_STATUS_NORMAL).equals(locked.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        LocalDateTime now = LocalDateTime.now();
        UserLoginSession session = new UserLoginSession();
        session.setUserId(userId);
        session.setToken(token);
        session.setLoginTime(now);
        session.setExpireTime(now.plusDays(TOKEN_EXPIRE_DAYS));
        session.setDeviceType(truncate(StringUtils.hasText(deviceType) ? deviceType.trim() : "mini", 32));
        if (StringUtils.hasText(clientIp)) {
            session.setClientIp(truncate(clientIp.trim(), 64));
        }
        session.setStatus(SESSION_STATUS_ACTIVE);
        session.setIsDelete(0);
        if (loginSessionMapper.insert(session) <= 0) {
            throw new BusinessException("登录会话创建失败，请稍后重试");
        }
        // 成功登录时更新最后活跃时间
        int activeUpdated = userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .set(User::getLastActiveTime, now)
                .set(User::getUpdateTime, now));
        if (activeUpdated <= 0) {
            throw new BusinessException("登录状态更新失败，请稍后重试");
        }

        // Redis Token 与数据库会话使用相同有效期（TokenCacheKey 默认 30 天）
        authTokenSupport.storeToken(token, userId);
        return token;
    }

    private LoginResult toLoginResult(String token, User user) {
        LoginResult result = new LoginResult();
        result.setToken(token);
        result.setUserId(user.getId());
        result.setNickname(user.getNickname());
        result.setAvatar(user.getAvatar());
        return result;
    }

    private String desensitizePhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "***";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private String truncate(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
