package com.ddmc.service.dto.review;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台商品评价列表行（商品与规格使用订单明细历史快照，商品下架/删除仍可追溯）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminReviewListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long reviewId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderItemId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    private String consumerNickname;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long spuId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    private String spuName;

    private String skuName;

    private String specText;

    private String unitName;

    private String imageUrl;

    private Integer score;

    private String content;

    /** 展示状态：0隐藏 1显示 */
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
