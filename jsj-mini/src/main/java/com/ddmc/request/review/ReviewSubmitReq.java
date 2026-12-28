package com.ddmc.request.review;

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

    private Integer score;

    private String content;
}
