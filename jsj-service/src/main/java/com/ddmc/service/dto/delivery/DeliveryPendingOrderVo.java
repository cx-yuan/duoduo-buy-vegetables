package com.ddmc.service.dto.delivery;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 待配送分组下的具体订单（A11 管理员查看）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryPendingOrderVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    /** 消费者昵称 */
    private String consumerNickname;

    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    private Integer orderStatus;

    private Integer payStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date payTime;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 是否存在待审核/审核通过的退款申请（存在时不得加入配送批次） */
    private Boolean hasActiveRefund;
}
