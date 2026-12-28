package com.ddmc.request.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 消费者修改个人资料请求（仅允许昵称与个人简介；不接收用户ID/状态/手机号/头像路径等字段）
 */
@Data
public class UpdateProfileReq {

    @NotBlank(message = "昵称不能为空")
    @Size(max = 30, message = "昵称长度不能超过30个字符")
    private String nickname;

    @Size(max = 100, message = "个人简介长度不能超过100个字符")
    private String bio;
}
