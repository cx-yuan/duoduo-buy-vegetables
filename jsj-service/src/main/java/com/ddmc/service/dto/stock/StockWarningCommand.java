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
 * 库存预警设置入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockWarningCommand", description = "库存预警设置入参")
public class StockWarningCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "库存预警数量")
    private Integer warningQuantity;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;
}
