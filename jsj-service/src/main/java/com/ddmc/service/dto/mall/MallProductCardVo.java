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

/**
 * 消费者端商品卡片（首页推荐、分类浏览、搜索结果）
 *
 * <p>价格来自启用 SKU 的 sale_price_cent，多规格商品返回真实价格区间；售罄状态按有效 SKU 是否有可售库存计算。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MallProductCardVo", description = "商城商品卡片")
public class MallProductCardVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SPU ID")
    private Long id;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @ApiModelProperty(value = "副标题")
    private String subtitle;

    @ApiModelProperty(value = "封面图（展示图第一张）")
    private String coverImage;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最低售价（分，字符串传输避免精度丢失）")
    private Long priceMinCent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最高售价（分，字符串传输避免精度丢失）")
    private Long priceMaxCent;

    @ApiModelProperty(value = "销售单位（仅当所有启用SKU销售单位一致时返回；单位不同时为空，前端不标注单位）")
    private String unitName;

    @ApiModelProperty(value = "是否售罄（无已初始化且有库存的启用SKU时为 true）")
    private Boolean soldOut;
}
