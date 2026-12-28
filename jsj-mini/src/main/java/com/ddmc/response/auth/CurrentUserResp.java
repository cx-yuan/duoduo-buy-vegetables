package com.ddmc.response.auth;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

/**
 * 当前登录用户信息
 */
@Data
public class CurrentUserResp {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    private String nickname;

    private String avatar;

    /** 个人简介 */
    private String bio;

    /** 脱敏手机号（未绑定手机号时为 null） */
    private String maskedPhone;
}
