package com.ddmc.service.dto.stock;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 库存列表查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockListQuery", description = "库存列表查询条件")
public class StockListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "商品名称（模糊匹配）")
    private String spuName;

    @ApiModelProperty(value = "商品分类ID（含下级分类）")
    private Long categoryId;

    @ApiModelProperty(value = "SKU名称或编码（模糊匹配）")
    private String skuKeyword;

    @ApiModelProperty(value = "SKU启停状态：0停用，1启用")
    private Integer skuStatus;

    @ApiModelProperty(value = "库存状态：0未初始化，1缺货，2库存预警，3库存正常")
    private Integer stockStatus;

    /**
     * 由服务层根据 categoryId 补全，不接受前端直接传入
     */
    private List<Long> categoryIds;
}
