package com.ddmc.service.dto.delivery;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 配送批次列表行（管理员 A11 与团长 L03 共用）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryBatchListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    private String batchNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 订单数量 */
    private Integer orderCount;

    /** 商品总件数 */
    private Integer totalQuantity;

    /** 批次状态：0待配送 1配送中 2已收货 */
    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date dispatchTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date receiveTime;
}
