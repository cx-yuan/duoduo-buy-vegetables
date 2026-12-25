package com.ddmc.service.dto.product;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 商品列表查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ProductListQuery", description = "商品列表查询条件")
public class ProductListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "商品名称（模糊匹配）")
    private String spuName;

    @ApiModelProperty(value = "商品编码（模糊匹配）")
    private String spuCode;

    @ApiModelProperty(value = "商品分类ID（含下级分类）")
    private Long categoryId;

    @ApiModelProperty(value = "上下架状态：0草稿，1已上架，2已下架")
    private Integer publishStatus;

    @ApiModelProperty(value = "推荐状态：0否，1是")
    private Integer isRecommend;

    /**
     * 由服务层根据 categoryId 补全（含所选分类及其所有下级分类），不接受前端直接传入
     */
    private List<Long> categoryIds;
}
