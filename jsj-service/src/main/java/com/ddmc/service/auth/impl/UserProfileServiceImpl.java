package com.ddmc.service.auth.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.ddmc.common.exception.BusinessException;
import com.ddmc.service.auth.UserProfileService;
import com.ddmc.service.dto.auth.UpdateProfileCommand;
import com.ddmc.service.dto.auth.UserProfileDto;
import com.ddmc.service.mapper.UserMapper;
import com.ddmc.service.mapper.UserSensitiveInfoMapper;
import com.ddmc.service.model.User;
import com.ddmc.service.model.UserSensitiveInfo;
import com.ddmc.service.support.AvatarStorage;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * 消费者个人资料服务实现（C15）
 *
 * <p>所有操作均以当前登录用户ID（由 UserContext 注入）为准，不接收客户端指定的用户ID；
 * 仅允许修改昵称、个人简介与头像，禁止修改账号状态、注册来源、登录手机号等敏感属性。</p>
 */
@Service
@Slf4j
public class UserProfileServiceImpl implements UserProfileService {

    private static final int USER_STATUS_NORMAL = 1;
    private static final int NICKNAME_MAX_LENGTH = 30;
    private static final int BIO_MAX_LENGTH = 100;

    @Resource
    private UserMapper userMapper;
    @Resource
    private UserSensitiveInfoMapper sensitiveInfoMapper;
    @Resource
    private AvatarStorage avatarStorage;

    @Override
    public UserProfileDto getProfile(Long userId) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        User user = requireActiveUser(userId);
        return buildProfile(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public UserProfileDto updateProfile(Long userId, UpdateProfileCommand command) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        requireActiveUser(userId);
        if (command == null) {
            throw new BusinessException("个人资料参数不能为空");
        }
        String nickname = command.getNickname() == null ? "" : command.getNickname().trim();
        if (!StringUtils.hasText(nickname)) {
            throw new BusinessException("昵称不能为空");
        }
        if (nickname.length() > NICKNAME_MAX_LENGTH) {
            throw new BusinessException("昵称长度不能超过" + NICKNAME_MAX_LENGTH + "个字符");
        }
        String bio = command.getBio() == null ? "" : command.getBio().trim();
        if (bio.length() > BIO_MAX_LENGTH) {
            throw new BusinessException("个人简介长度不能超过" + BIO_MAX_LENGTH + "个字符");
        }
        String finalBio = bio.isEmpty() ? null : bio;
        int rows = userMapper.update(null, Wrappers.<User>lambdaUpdate()
                .eq(User::getId, userId)
                .eq(User::getIsDelete, 0)
                .set(User::getNickname, nickname)
                .set(User::getBio, finalBio)
                .set(User::getUpdateTime, LocalDateTime.now()));
        if (rows <= 0) {
            throw new BusinessException("个人资料更新失败，请重试");
        }
        log.info("[profile] 消费者更新个人资料 userId={}", userId);
        return getProfile(userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class, isolation = Isolation.READ_COMMITTED)
    public UserProfileDto updateAvatar(Long userId, String originalFilename, byte[] content) {
        if (userId == null) {
            throw new BusinessException("未登录");
        }
        // 用户行锁串行化同一消费者的并发头像更新，保证旧头像读取、引用判断与更新顺序一致
        User locked = userMapper.lockById(userId);
        if (locked == null || Integer.valueOf(1).equals(locked.getIsDelete())) {
            throw new BusinessException("用户不存在");
        }
        if (!Integer.valueOf(USER_STATUS_NORMAL).equals(locked.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        String oldAvatar = locked.getAvatar();
        String newAvatar = avatarStorage.storeAvatar(userId, originalFilename, content);
        // 事务回滚/异常时清理本次新增且未被引用的头像文件（新路径唯一且仅本次事务写入）
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != TransactionSynchronization.STATUS_COMMITTED) {
                        avatarStorage.deleteOwnedAvatarQuietly(userId, newAvatar);
                    }
                }
            });
        }
        int rows;
        try {
            rows = userMapper.update(null, Wrappers.<User>lambdaUpdate()
                    .eq(User::getId, userId)
                    .eq(User::getIsDelete, 0)
                    .set(User::getAvatar, newAvatar)
                    .set(User::getUpdateTime, LocalDateTime.now()));
        } catch (RuntimeException e) {
            if (!TransactionSynchronizationManager.isSynchronizationActive()) {
                avatarStorage.deleteOwnedAvatarQuietly(userId, newAvatar);
            }
            throw e;
        }
        if (rows <= 0) {
            if (!TransactionSynchronizationManager.isSynchronizationActive()) {
                avatarStorage.deleteOwnedAvatarQuietly(userId, newAvatar);
            }
            throw new BusinessException("头像更新失败，请重试");
        }
        scheduleCleanupOldAvatarAfterCommit(userId, oldAvatar, newAvatar);
        log.info("[profile] 消费者更新头像 userId={}", userId);
        return getProfile(userId);
    }

    private User requireActiveUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || Integer.valueOf(1).equals(user.getIsDelete())) {
            throw new BusinessException("用户不存在");
        }
        if (!Integer.valueOf(USER_STATUS_NORMAL).equals(user.getStatus())) {
            throw new BusinessException("账号已被禁用，请联系客服");
        }
        return user;
    }

    private UserProfileDto buildProfile(User user) {
        UserProfileDto dto = new UserProfileDto();
        dto.setUserId(user.getId());
        dto.setNickname(user.getNickname());
        dto.setAvatar(user.getAvatar());
        dto.setBio(user.getBio());
        UserSensitiveInfo info = sensitiveInfoMapper.selectOne(
                Wrappers.<UserSensitiveInfo>lambdaQuery()
                        .eq(UserSensitiveInfo::getUserId, user.getId())
                        .last("limit 1"));
        dto.setMaskedPhone(maskPhone(info == null ? null : info.getPhone()));
        return dto;
    }

    /**
     * 旧头像仅在数据库事务成功提交后清理：
     * <ul>
     *     <li>仅当旧头像属于当前消费者的独立命名空间 /profile/avatar/consumer/{userId}/... 时才可能清理；
     *         历史路径、外部 URL（含微信头像）、后台管理员/团长头像、他人头像一律保留</li>
     *     <li>清理前确认不存在其他有效引用：其他未删除消费者 + 有效后台账号（sys_user.del_flag = '0'）</li>
     * </ul>
     */
    private void scheduleCleanupOldAvatarAfterCommit(Long userId, String oldAvatar, String newAvatar) {
        if (!StringUtils.hasText(oldAvatar) || oldAvatar.equals(newAvatar)) {
            return;
        }
        if (!avatarStorage.isOwnedConsumerAvatarPath(userId, oldAvatar)) {
            return;
        }
        Long consumerRefs = userMapper.selectCount(Wrappers.<User>lambdaQuery()
                .eq(User::getAvatar, oldAvatar)
                .ne(User::getId, userId));
        if (consumerRefs != null && consumerRefs > 0) {
            return;
        }
        Integer adminRefs = userMapper.countAdminUsersByAvatar(oldAvatar);
        if (adminRefs != null && adminRefs > 0) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    avatarStorage.deleteOwnedAvatarQuietly(userId, oldAvatar);
                }
            });
        } else {
            avatarStorage.deleteOwnedAvatarQuietly(userId, oldAvatar);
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
}
