package com.ddmc.service.dto.delivery;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 待配送订单汇总分组行（按自提点 + 提货日期分组）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryPendingGroupVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    /** 自提点名称（当前资料） */
    private String pickupPointName;

    /** 自提点完整地址（当前资料） */
    private String pickupPointAddress;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 待配送订单数量 */
    private Integer orderCount;

    /** 商品总件数 */
    private Integer totalQuantity;

    /** 商品配送明细（按SKU汇总） */
    private List<DeliverySkuSummaryVo> skuList = new ArrayList<>();
}
