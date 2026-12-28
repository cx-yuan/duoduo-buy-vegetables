package com.ddmc.service.dto.review;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 订单待评价商品及评价资格（后端返回，前端不得仅根据订单状态推断）
 */
@Getter
@Setter
@NoArgsConstructor
public class OrderReviewInfoVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private Integer orderStatus;

    private Integer payStatus;

    /** 订单整体是否具备评价资格（已完成、已支付且无进行中退款申请） */
    private Boolean reviewEligible;

    /** 不可评价原因（具备资格时为空） */
    private String blockReason;

    private Integer totalItemCount;

    private Integer reviewedItemCount;

    private Integer unreviewedItemCount;

    /** 是否全部商品已评价 */
    private Boolean allReviewed;

    /** 是否还有可评价商品（reviewEligible && unreviewedItemCount > 0） */
    private Boolean canReview;

    private List<OrderReviewItemVo> items = new ArrayList<>();
}
