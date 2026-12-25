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
 * 库存初始化入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockInitCommand", description = "库存初始化入参")
public class StockInitCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "初始库存数量，允许为0")
    private Integer stockQuantity;

    @ApiModelProperty(value = "库存预警数量，默认0")
    private Integer warningQuantity;

    @ApiModelProperty(value = "备注")
    private String remark;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;
}
