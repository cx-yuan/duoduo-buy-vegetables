package com.ddmc.service.dto.product;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 商品列表行
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ProductListVo", description = "商品列表行")
public class ProductListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SPU ID")
    private Long id;

    @ApiModelProperty(value = "商品编码")
    private String spuCode;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "分类ID")
    private Long categoryId;

    @ApiModelProperty(value = "分类名称")
    private String categoryName;

    @ApiModelProperty(value = "封面图（展示图第一张）")
    private String coverImage;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最低售价（分，字符串传输避免精度丢失）")
    private Long priceMinCent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最高售价（分，字符串传输避免精度丢失）")
    private Long priceMaxCent;

    @ApiModelProperty(value = "上下架状态：0草稿，1已上架，2已下架")
    private Integer publishStatus;

    @ApiModelProperty(value = "推荐状态：0否，1是")
    private Integer isRecommend;

    @ApiModelProperty(value = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @ApiModelProperty(value = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
