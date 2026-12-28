package com.ddmc.service.auth.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserSensitiveInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 新用户注册独立事务处理器（jsj-service）
 *
 * <p>将「创建 user + 写入 user_sensitive_info」放在独立的 REQUIRES_NEW 事务中：
 * 当并发注册触发唯一约束（如手机号唯一索引）时整个注册事务回滚，
 * 不会留下无敏感信息的孤立用户记录；调用方在事务外捕获唯一键冲突后重新读取已存在账号。</p>
 */
@Service
public class NewUserRegistrar {

    private static final int USER_STATUS_NORMAL = 1;
    private static final int SOURCE_PHONE = 2;
    private static final int SOURCE_WX_MINI = 3;

    @Resource
    private UserMapper userMapper;

    @Resource
    private UserSensitiveInfoMapper sensitiveInfoMapper;

    /**
     * 手机号首次登录自动注册（同一事务写入 user 与 user_sensitive_info）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public User registerByPhone(String phone) {
        UserSensitiveInfo existing = sensitiveInfoMapper.selectOne(
                Wrappers.<UserSensitiveInfo>lambdaQuery()
                        .eq(UserSensitiveInfo::getPhone, phone)
                        .last("limit 1"));
        if (existing != null) {
            return loadActiveUser(existing.getUserId());
        }
        User user = createNewUser("用户" + phone.substring(phone.length() - 4), null, SOURCE_PHONE);
        UserSensitiveInfo info = new UserSensitiveInfo();
        info.setUserId(user.getId());
        info.setPhone(phone);
        info.setIsDelete(0);
        // 唯一约束冲突时抛出 DuplicateKeyException，由事务代理回滚整个注册（含 user 插入）
        sensitiveInfoMapper.insert(info);
        return user;
    }

    /**
     * 微信 openId 首次登录自动注册（同一事务写入 user 与 user_sensitive_info）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public User registerByOpenId(String openId, String unionId, String nickname, String avatar) {
        UserSensitiveInfo existing = sensitiveInfoMapper.selectOne(
                Wrappers.<UserSensitiveInfo>lambdaQuery()
                        .eq(UserSensitiveInfo::getOpenId, openId)
                        .last("limit 1"));
        if (existing != null) {
            return loadActiveUser(existing.getUserId());
        }
        User user = createNewUser(
                StringUtils.hasText(nickname) ? nickname : "微信用户" + Integer.toHexString(java.util.concurrent.ThreadLocalRandom.current().nextInt(0x10000)),
                normalizeExternalAvatar(avatar),
                SOURCE_WX_MINI);
        UserSensitiveInfo info = new UserSensitiveInfo();
        info.setUserId(user.getId());
        info.setOpenId(openId);
        if (StringUtils.hasText(unionId)) {
            info.setUnionId(unionId);
        }
        info.setIsDelete(0);
        sensitiveInfoMapper.insert(info);
        return user;
    }

    /**
     * 微信首次注册传入的头像仅接受外部 http(s) 地址（长度不超过 user.avatar 上限）；
     * 本地相对路径（如 /profile/...）或其他非法值一律忽略，避免被误认为本地头像文件归属依据。
     */
    private String normalizeExternalAvatar(String avatar) {
        if (!StringUtils.hasText(avatar)) {
            return null;
        }
        String value = avatar.trim();
        if (value.length() > 255) {
            return null;
        }
        if (value.contains("..") || !value.matches("(?i)^https?://.+")) {
            return null;
        }
        return value;
    }

    private User createNewUser(String nickname, String avatar, Integer sourceType) {
        User user = new User();
        user.setNickname(nickname);
        user.setAvatar(avatar);
        user.setStatus(USER_STATUS_NORMAL);
        user.setSourceType(sourceType);
        user.setRegisterTime(LocalDateTime.now());
        user.setLastActiveTime(LocalDateTime.now());
        user.setIsDelete(0);
        int rows = userMapper.insert(user);
        if (rows <= 0 || user.getId() == null) {
            throw new BusinessException("注册失败，请重试");
        }
        return user;
    }

    private User loadActiveUser(Long userId) {
        User user = userId == null ? null : userMapper.selectById(userId);
        if (user == null || Integer.valueOf(1).equals(user.getIsDelete())) {
            throw new BusinessException("账号异常，请联系客服");
        }
        if (!Integer.valueOf(USER_STATUS_NORMAL).equals(user.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        return user;
    }
}
