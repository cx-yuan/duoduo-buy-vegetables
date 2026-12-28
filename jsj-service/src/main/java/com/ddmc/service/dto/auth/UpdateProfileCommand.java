package com.ddmc.service.dto.auth;

import lombok.Data;

/**
 * 消费者个人资料修改入参（仅允许修改昵称与个人简介，不接收用户ID/状态/手机号等敏感字段）
 */
@Data
public class UpdateProfileCommand {

    private String nickname;

    private String bio;
}
