package com.ddmc.service.dto.product;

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
import java.util.List;

/**
 * 商品新增/编辑入参（SPU + 销售规格 + SKU + 图片 统一提交）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ProductSaveCommand", description = "商品新增/编辑入参")
public class ProductSaveCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品SPU ID，新增为空")
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "商品分类ID")
    private Long categoryId;

    @ApiModelProperty(value = "商品编码")
    private String spuCode;

    @ApiModelProperty(value = "商品名称")
    private String spuName;

    @ApiModelProperty(value = "副标题")
    private String subtitle;

    @ApiModelProperty(value = "品牌名称")
    private String brandName;

    @ApiModelProperty(value = "商品产地")
    private String originPlace;

    @ApiModelProperty(value = "储存类型：0未指定，1常温，2冷藏，3冷冻")
    private Integer storageType;

    @ApiModelProperty(value = "储存说明")
    private String storageDesc;

    @ApiModelProperty(value = "商品详情（富文本）")
    private String detailContent;

    @ApiModelProperty(value = "上下架状态：0草稿，1已上架，2已下架")
    private Integer publishStatus;

    @ApiModelProperty(value = "推荐状态：0否，1是")
    private Integer isRecommend;

    @ApiModelProperty(value = "乐观锁版本号：编辑保存时必须回传详情中的版本号，新增无需传")
    private Integer version;

    @ApiModelProperty(value = "销售规格列表，为空表示无规格（单规格）商品")
    private List<SpecItem> specs = new ArrayList<>();

    @ApiModelProperty(value = "SKU列表")
    private List<SkuItem> skus = new ArrayList<>();

    @ApiModelProperty(value = "商品展示图相对路径列表（按顺序）")
    private List<String> displayImages = new ArrayList<>();

    @ApiModelProperty(value = "商品详情图相对路径列表（按顺序）")
    private List<String> detailImages = new ArrayList<>();

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;

    /**
     * 销售规格
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class SpecItem implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "规格ID，新增规格为空")
        private Long id;

        @ApiModelProperty(value = "规格名称")
        private String specName;

        @ApiModelProperty(value = "排序")
        private Integer sortOrder;

        @ApiModelProperty(value = "规格值列表")
        private List<ValueItem> values = new ArrayList<>();
    }

    /**
     * 销售规格值
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class ValueItem implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "规格值ID，新增规格值为空")
        private Long id;

        @ApiModelProperty(value = "客户端引用键：已存在的规格值等于其ID字符串，新增规格值由前端生成唯一临时键")
        private String clientKey;

        @ApiModelProperty(value = "规格值名称")
        private String valueName;

        @ApiModelProperty(value = "排序")
        private Integer sortOrder;
    }

    /**
     * SKU
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class SkuItem implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "SKU ID，新增SKU为空")
        private Long id;

        @ApiModelProperty(value = "SKU编码")
        private String skuCode;

        @ApiModelProperty(value = "SKU名称")
        private String skuName;

        @ApiModelProperty(value = "商品条码")
        private String barcode;

        @ApiModelProperty(value = "销售单位")
        private String unitName;

        @ApiModelProperty(value = "净重（克）")
        private Integer netWeightG;

        @ApiModelProperty(value = "保质期（天）")
        private Integer shelfLifeDays;

        @ApiModelProperty(value = "售价（分）")
        private Long salePriceCent;

        @ApiModelProperty(value = "参考价（分）")
        private Long marketPriceCent;

        @ApiModelProperty(value = "状态：0停用，1启用")
        private Integer status;

        @ApiModelProperty(value = "排序")
        private Integer sortOrder;

        @ApiModelProperty(value = "规格值引用键列表（对应 SpecItem.values 的 clientKey），无规格商品为空")
        private List<String> specValueKeys = new ArrayList<>();

        @ApiModelProperty(value = "SKU专属图片相对路径")
        private String imageUrl;
    }
}
