package com.ddmc.service.dto.review;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 消费者提交商品评价入参（C13；user_id/spu_id/sku_id 由服务端按真实订单明细获取）
 */
@Getter
@Setter
@NoArgsConstructor
public class ReviewSubmitCommand {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderItemId;

    /** 评分：1至5的整数 */
    private Integer score;

    /** 评价内容（可选，允许仅评分，最多1000字符） */
    private String content;
}
