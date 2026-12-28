package com.ddmc.service.dto.delivery;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 待配送分组详情（自提点 + 提货日期）：SKU汇总 + 具体订单清单
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryPendingGroupDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    private String pickupPointAddress;

    private String pickupDate;

    private Integer orderCount;

    private Integer totalQuantity;

    private List<DeliverySkuSummaryVo> skuList = new ArrayList<>();

    private List<DeliveryPendingOrderVo> orders = new ArrayList<>();
}
