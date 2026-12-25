package com.ddmc.service.dto.auth;

import lombok.Data;

@Data
public class PhoneLoginCommand {

    private String phone;
    private String code;
    /** 设备类型（如 mini / uni / h5），用于记录登录会话 */
    private String deviceType;
    /** 客户端IP，用于记录登录会话 */
    private String clientIp;
}
