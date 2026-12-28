package com.ddmc.service.dto.review;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 订单待评价商品项（含评价资格与已评价信息）
 */
@Getter
@Setter
@NoArgsConstructor
public class OrderReviewItemVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderItemId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long spuId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    /** 商品名称快照 */
    private String spuName;

    private String skuName;

    private String specText;

    private String unitName;

    private String imageUrl;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long unitPriceCent;

    private Integer quantity;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long amountCent;

    /** 是否已评价 */
    private Boolean reviewed;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long reviewId;

    private Integer reviewScore;

    /** 展示状态：0隐藏 1显示 */
    private Integer reviewStatus;

    private String reviewContent;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date reviewTime;

    /** 当前是否可评价 */
    private Boolean canReview;

    /** 不可评价原因 */
    private String blockReason;
}
