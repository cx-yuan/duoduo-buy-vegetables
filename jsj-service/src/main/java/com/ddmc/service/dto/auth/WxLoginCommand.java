package com.ddmc.service.dto.auth;

import lombok.Data;

@Data
public class WxLoginCommand {

    private String code;
    private String nickname;
    private String avatar;
    /** 设备类型（如 mini / uni / h5），用于记录登录会话 */
    private String deviceType;
    /** 客户端IP，用于记录登录会话 */
    private String clientIp;
}
