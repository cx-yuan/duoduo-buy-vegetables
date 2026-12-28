package com.ddmc.service.auth;

import com.ddmc.service.dto.auth.UpdateProfileCommand;
import com.ddmc.service.dto.auth.UserProfileDto;

/**
 * 消费者个人资料服务（C15）
 */
public interface UserProfileService {

    /**
     * 查询当前登录消费者个人资料（手机号脱敏展示）
     */
    UserProfileDto getProfile(Long userId);

    /**
     * 修改当前登录消费者昵称与个人简介（仅允许修改 nickname / bio）
     */
    UserProfileDto updateProfile(Long userId, UpdateProfileCommand command);

    /**
     * 上传并更新当前登录消费者头像（保存相对资源路径 /profile/avatar/...）
     */
    UserProfileDto updateAvatar(Long userId, String originalFilename, byte[] content);
}
