package com.ddmc.request.review;

import com.ddmc.service.util.StrictIntegerDeserializer;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 消费者提交商品评价请求（C13）
 */
@Getter
@Setter
@NoArgsConstructor
public class ReviewSubmitReq {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderItemId;

    /** 评分：仅接受 JSON 整数（1至5），小数/字符串/布尔等非法类型在反序列化阶段直接拒绝，避免小数被截断 */
    @JsonDeserialize(using = StrictIntegerDeserializer.class)
    private Integer score;

    private String content;
}
