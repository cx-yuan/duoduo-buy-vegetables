package com.ddmc.service.dto.refund;

import com.ddmc.service.dto.order.OrderItemVo;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 团长端售后记录详情（L07，只读）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderRefundDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private Integer orderStatus;

    private Integer payStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderPaidAmountCent;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    private String reason;

    private String description;

    private List<String> imageUrls = new ArrayList<>();

    /** 数据库原始 image_urls JSON 文本（内部映射用，不输出给前端） */
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String imageUrlsText;

    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date auditTime;

    private String auditRemark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date refundTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    private String consumerNickname;

    /** 手机号（服务层脱敏） */
    private String consumerPhone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    private String pickupPointAddress;

    private String pickupContactName;

    private String pickupContactPhone;

    private String pickupDate;

    private Integer totalQuantity;

    /** 退款进度等待原因 */
    private String waitReason;

    private List<OrderItemVo> items = new ArrayList<>();
}
