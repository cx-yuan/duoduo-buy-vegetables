package com.ddmc.service.dto.verify;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 提货码查询/核销入参（团长端 L05）
 */
@Getter
@Setter
@NoArgsConstructor
public class PickupCodeCommand {

    /** 提货码（8位字母数字，服务端去除前后空格并统一大写后严格校验） */
    private String pickupCode;
}
