package com.ddmc.service.dto.review;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台商品评价详情（评价人信息、评分内容、展示状态、关联订单、商品及规格历史快照）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminReviewDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long reviewId;

    private Integer score;

    private String content;

    /** 展示状态：0隐藏 1显示 */
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    // ---------- 评价人基本信息 ----------
    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    private String consumerNickname;

    /** 手机号（服务层脱敏） */
    private String consumerPhone;

    private String consumerAvatar;

    private Integer consumerStatus;

    // ---------- 关联订单 ----------
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private Integer orderStatus;

    private Integer payStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date orderCreateTime;

    // ---------- 商品及规格历史快照（订单明细） ----------
    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderItemId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long spuId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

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
}
