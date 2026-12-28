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
 * 后台售后退款详情（申请信息、消费者、订单、商品快照、自提点及配送、凭证、审核退款记录）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminRefundDetailVo {

    // ---------- 退款申请信息 ----------
    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    /** 退款状态：0待审核 1待退款 2审核拒绝 3已退款 */
    private Integer status;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    private String reason;

    private String description;

    private List<String> imageUrls = new ArrayList<>();

    /** 数据库原始 image_urls JSON 文本（内部映射用，不输出给前端） */
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String imageUrlsText;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    // ---------- 审核及退款记录 ----------
    @JsonSerialize(using = ToStringSerializer.class)
    private Long auditBy;

    private String auditByName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date auditTime;

    private String auditRemark;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date refundTime;

    // ---------- 订单信息 ----------
    private Integer orderStatus;

    private Integer payStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderTotalAmountCent;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderPaidAmountCent;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderRefundAmountCent;

    private Integer orderTotalQuantity;

    private String pickupDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date orderCreateTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date payTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deliveryTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date receiveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date finishTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date cancelTime;

    private String orderRemark;

    // ---------- 消费者信息 ----------
    @JsonSerialize(using = ToStringSerializer.class)
    private Long consumerId;

    private String consumerNickname;

    /** 手机号（服务层脱敏） */
    private String consumerPhone;

    private String consumerAvatar;

    private Integer consumerStatus;

    // ---------- 自提点快照及配送状态 ----------
    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    private String pickupPointAddress;

    private String pickupContactName;

    private String pickupContactPhone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    private String batchNo;

    /** 配送批次状态：0待配送 1配送中 2已收货 */
    private Integer batchStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date batchDispatchTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date batchReceiveTime;

    /** 是否可执行模拟退款 */
    private Boolean canExecuteRefund;

    /** 暂不可执行退款的原因 */
    private String executeBlockReason;

    // ---------- 商品明细及历史快照 ----------
    private List<OrderItemVo> items = new ArrayList<>();
}
