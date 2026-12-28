package com.ddmc.service.dto.favorite;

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
 * 我的收藏列表项（以 SPU 为单位）
 *
 * <p>已收藏商品后续失效（下架、删除、分类停用、规格停用、售罄）时仍保留记录并返回，
 * 通过 available / soldOut 标识商品当前可售状态，前端展示不可用状态并允许取消收藏。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "FavoriteListVo", description = "我的收藏列表项")
public class FavoriteListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "收藏商品SPU ID")
    private Long spuId;

    @ApiModelProperty(value = "商品名称（商品已物理不存在时为空）")
    private String spuName;

    @ApiModelProperty(value = "副标题")
    private String subtitle;

    @ApiModelProperty(value = "封面图")
    private String coverImage;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最低售价（分，字符串传输避免精度丢失）")
    private Long priceMinCent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最高售价（分，字符串传输避免精度丢失）")
    private Long priceMaxCent;

    @ApiModelProperty(value = "销售单位（仅启用SKU单位一致时返回）")
    private String unitName;

    @ApiModelProperty(value = "是否售罄（无已初始化且有库存的启用SKU）")
    private Boolean soldOut;

    @ApiModelProperty(value = "商品当前是否可见可售（未删除、已上架、分类有效且存在启用SKU）")
    private Boolean available;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "收藏时间")
    private Date favoriteTime;
}
