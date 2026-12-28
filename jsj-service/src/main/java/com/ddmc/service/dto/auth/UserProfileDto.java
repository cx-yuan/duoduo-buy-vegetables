package com.ddmc.service.dto.auth;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

@Data
public class UserProfileDto {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;
    private String nickname;
    private String avatar;
    /** 个人简介 */
    private String bio;
    /** 脱敏手机号（未绑定手机号时为 null） */
    private String maskedPhone;
}
