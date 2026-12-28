package com.ddmc.service.dto.refund;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * 消费者提交售后退款申请入参（C12，不接收客户端金额）
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundApplyCommand {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    /** 退款原因（必填，最长128字符） */
    private String reason;

    /** 退款说明（可选，最长500字符） */
    private String description;

    /** 退款凭证图片相对路径列表（可选，最多3张，仅允许当前消费者本人上传的文件） */
    private List<String> imageUrls;
}
