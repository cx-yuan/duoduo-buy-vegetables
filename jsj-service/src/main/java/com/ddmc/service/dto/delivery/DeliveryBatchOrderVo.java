package com.ddmc.service.dto.delivery;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 配送批次关联订单行
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryBatchOrderVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private String consumerNickname;

    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    private Integer orderStatus;

    private Integer payStatus;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date payTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date deliveryTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date receiveTime;
}
