package com.ddmc.service.dto.mall;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.List;

/**
 * 消费者端商品列表查询条件（C04 分类浏览与搜索）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MallProductQuery", description = "商城商品列表查询条件")
public class MallProductQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "分类ID（包含其下级分类）")
    private Long categoryId;

    @ApiModelProperty(value = "关键词（商品名称、副标题）")
    private String keyword;

    @ApiModelProperty(value = "排序：default 默认，priceAsc 价格升序，priceDesc 价格降序")
    private String sortType;

    @ApiModelProperty(value = "页码，从1开始")
    private Integer pageNum;

    @ApiModelProperty(value = "每页数量")
    private Integer pageSize;

    /**
     * 有效分类ID集合（由服务层按分类树计算，忽略前端传入）
     */
    private List<Long> categoryIds;
}
