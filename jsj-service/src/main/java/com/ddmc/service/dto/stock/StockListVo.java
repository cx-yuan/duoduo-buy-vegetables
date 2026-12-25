package com.ddmc.service.dto.stock;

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
 * 库存列表行（以SKU为主，未初始化库存的SKU同样返回，库存字段为空）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "StockListVo", description = "库存列表行")
public class StockListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "库存记录ID，未初始化时为空")
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "SKU ID")
    private Long skuId;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SPU ID")
    private Long spuId;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @ApiModelProperty(value = "商品缩略图（展示图第一张）")
    private String coverImage;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "分类ID")
    private Long categoryId;

    @ApiModelProperty(value = "分类名称")
    private String categoryName;

    @ApiModelProperty(value = "SKU编码")
    private String skuCode;

    @ApiModelProperty(value = "SKU名称")
    private String skuName;

    @ApiModelProperty(value = "规格组合")
    private String specText;

    @ApiModelProperty(value = "销售单位")
    private String unitName;

    @ApiModelProperty(value = "当前可售库存，未初始化时为空")
    private Integer stockQuantity;

    @ApiModelProperty(value = "库存预警数量，未初始化时为空")
    private Integer warningQuantity;

    @ApiModelProperty(value = "库存状态：0未初始化，1缺货，2库存预警，3库存正常")
    private Integer stockStatus;

    @ApiModelProperty(value = "SKU状态：0停用，1启用")
    private Integer skuStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "最后更新时间（库存记录更新时间，未初始化时为空）")
    private Date updateTime;
}
