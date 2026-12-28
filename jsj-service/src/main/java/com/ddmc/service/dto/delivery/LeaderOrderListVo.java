package com.ddmc.service.dto.delivery;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 团长端自提订单列表行（L04）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderOrderListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    /** 消费者昵称 */
    private String consumerNickname;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    /** 商品总数量 */
    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 订单状态：3待自提 4已完成 */
    private Integer orderStatus;

    /** 关联最新退款申请状态：0待审核 1待退款 2审核拒绝 3已退款（无退款申请为空） */
    private Integer refundStatus;

    /** 关联最新退款单号 */
    private String refundNo;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deliveryTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date receiveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
