package com.ddmc.service.dto.order;

import com.ddmc.service.dto.pickup.ConsumerPickupPointVo;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * 订单确认预览结果（只读，不创建订单、不扣减库存、不清空购物车）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "OrderPreviewVo", description = "订单确认预览")
public class OrderPreviewVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "当前常用自提点（未选择时为空；已停用时 available=false）")
    private ConsumerPickupPointVo pickupPoint;

    @ApiModelProperty(value = "预计提货日期（中国时区，今日下单次日自提，yyyy-MM-dd）")
    private String pickupDate;

    @ApiModelProperty(value = "本次结算商品（仅当前用户勾选且有效的购物车记录）")
    private List<OrderPreviewItemVo> items = new ArrayList<>();

    @ApiModelProperty(value = "商品总数量")
    private Integer totalQuantity = 0;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "应付金额（分，字符串传输）")
    private Long totalAmountCent = 0L;

    @ApiModelProperty(value = "是否可提交订单")
    private Boolean canSubmit = false;

    @ApiModelProperty(value = "不可提交原因（可提交时为空）")
    private String submitBlockReason;
}
