package com.ddmc.request.refund;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 消费者提交退款申请请求（C12）
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundApplyReq {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String reason;

    private String description;

    private List<String> imageUrls;
}
