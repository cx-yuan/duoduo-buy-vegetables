package com.ddmc.service.dto.mall;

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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 消费者端商品详情（C05）
 *
 * <p>SKU 数据包含启用与停用记录（通过 status 区分），库存来自 dd_product_stock.stock_quantity；
 * 库存未初始化时 stockInitialized=false 且 available=false。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MallProductDetailVo", description = "商城商品详情")
public class MallProductDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SPU ID")
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "分类ID")
    private Long categoryId;

    @ApiModelProperty(value = "分类名称")
    private String categoryName;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @ApiModelProperty(value = "副标题")
    private String subtitle;

    @ApiModelProperty(value = "品牌")
    private String brandName;

    @ApiModelProperty(value = "产地")
    private String originPlace;

    @ApiModelProperty(value = "储存类型：0未指定，1常温，2冷藏，3冷冻")
    private Integer storageType;

    @ApiModelProperty(value = "储存说明")
    private String storageDesc;

    @ApiModelProperty(value = "商品详情富文本")
    private String detailContent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最低售价（分，字符串传输避免精度丢失）")
    private Long priceMinCent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "启用SKU最高售价（分，字符串传输避免精度丢失）")
    private Long priceMaxCent;

    @ApiModelProperty(value = "销售单位（仅当所有启用SKU销售单位一致时返回；单位不同时为空，前端不标注单位）")
    private String unitName;

    @ApiModelProperty(value = "展示图（SPU公共轮播图）")
    private List<ImageVo> displayImages = new ArrayList<>();

    @ApiModelProperty(value = "详情图")
    private List<ImageVo> detailImages = new ArrayList<>();

    @ApiModelProperty(value = "销售规格及规格值")
    private List<SpecVo> specs = new ArrayList<>();

    @ApiModelProperty(value = "SKU列表（含启用与停用，通过 status 区分）")
    private List<SkuVo> skus = new ArrayList<>();

    @ApiModelProperty(value = "商品评价列表（未删除且显示）")
    private List<MallReviewVo> reviews = new ArrayList<>();

    @ApiModelProperty(value = "评价数量")
    private Integer reviewCount;

    @ApiModelProperty(value = "平均评分（保留1位小数，无评价时为空）")
    private Double reviewAvgScore;

    /**
     * 图片
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class ImageVo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        private String imageUrl;

        private String altText;

        private Integer sortOrder;
    }

    /**
     * 销售规格
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class SpecVo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        private String specName;

        private Integer sortOrder;

        private List<SpecValueVo> values = new ArrayList<>();
    }

    /**
     * 规格值
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class SpecValueVo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        private String valueName;

        private Integer sortOrder;
    }

    /**
     * SKU（含库存与规格组合信息）
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class SkuVo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        private String skuName;

        private String unitName;

        private Integer netWeightG;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long salePriceCent;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long marketPriceCent;

        @ApiModelProperty(value = "SKU状态：0停用，1启用")
        private Integer status;

        private Integer sortOrder;

        @JsonSerialize(contentUsing = ToStringSerializer.class)
        @ApiModelProperty(value = "规格值ID列表（按规格顺序）")
        private List<Long> specValueIds = new ArrayList<>();

        @ApiModelProperty(value = "规格组合文本")
        private String specText;

        @ApiModelProperty(value = "SKU专属图片相对路径")
        private String imageUrl;

        @ApiModelProperty(value = "当前库存（库存未初始化时为空）")
        private Integer stockQuantity;

        @ApiModelProperty(value = "库存是否已初始化")
        private Boolean stockInitialized;

        @ApiModelProperty(value = "是否可购买（SKU启用且库存已初始化且库存大于0）")
        private Boolean available;

        @ApiModelProperty(value = "是否售罄（SKU启用但库存未初始化或库存为0）")
        private Boolean soldOut;
    }
}
