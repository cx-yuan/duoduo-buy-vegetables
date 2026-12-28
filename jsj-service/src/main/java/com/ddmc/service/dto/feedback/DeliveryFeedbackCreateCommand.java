package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长提交配送异常反馈入参（L06）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryFeedbackCreateCommand {

    /** 配送批次ID */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    /** 异常类型：1商品短缺 2商品破损 3其他异常 */
    private Integer feedbackType;

    /** 涉及商品SKU ID（短缺/破损必填；其他异常可选） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    /** 异常数量（正整数；短缺/破损必填；其他异常可选） */
    private Integer quantity;

    /** 异常说明（必填，去除首尾空格后非空，最长500字符） */
    private String content;

    /** 操作人（后台登录账号ID，由控制器注入，不接收前端传值） */
    private Long operatorId;
}
