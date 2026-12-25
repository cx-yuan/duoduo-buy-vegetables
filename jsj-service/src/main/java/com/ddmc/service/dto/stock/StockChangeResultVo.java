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
 * 库存变动结果
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockChangeResultVo", description = "库存变动结果")
public class StockChangeResultVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "SKU ID")
    private Long skuId;

    @ApiModelProperty(value = "变动前库存")
    private Integer beforeQuantity;

    @ApiModelProperty(value = "变动数量（增加为正数，减少为负数）")
    private Integer changeQuantity;

    @ApiModelProperty(value = "变动后库存")
    private Integer afterQuantity;

    @ApiModelProperty(value = "库存状态：1缺货，2库存预警，3库存正常")
    private Integer stockStatus;

    @ApiModelProperty(value = "是否发生实际库存变化（盘点数量与当前库存一致时为false，不生成流水）")
    private Boolean changed;
}
