package com.ddmc.service.dto.stock;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 盘点调整入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockAdjustCommand", description = "盘点调整入参")
public class StockAdjustCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "实际盘点库存数量")
    private Integer actualQuantity;

    @ApiModelProperty(value = "调整原因")
    private String remark;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;
}
