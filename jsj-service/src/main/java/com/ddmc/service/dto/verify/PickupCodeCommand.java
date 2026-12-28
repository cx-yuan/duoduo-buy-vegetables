package com.ddmc.service.dto.verify;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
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

    /** 确认核销时与预览绑定的订单ID（服务端校验其与实际提货码对应关系，不允许仅凭订单ID核销） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;
}
