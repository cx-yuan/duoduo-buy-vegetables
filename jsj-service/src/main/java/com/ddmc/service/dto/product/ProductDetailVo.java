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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 商品详情（只读展示）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ProductDetailVo", description = "商品详情")
public class ProductDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long categoryId;

    private String categoryName;

    private String spuCode;

    private String spuName;

    private String subtitle;

    private String brandName;

    private String originPlace;

    private Integer storageType;

    private String storageDesc;

    private String detailContent;

    private Integer publishStatus;

    private Integer isRecommend;

    @ApiModelProperty(value = "乐观锁版本号，编辑保存时必须原样回传")
    private Integer version;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;

    private List<SpecVo> specs = new ArrayList<>();

    private List<SkuVo> skus = new ArrayList<>();

    private List<ImageVo> displayImages = new ArrayList<>();

    private List<ImageVo> detailImages = new ArrayList<>();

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
     * 销售规格值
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
     * SKU
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class SkuVo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        private String skuCode;

        private String skuName;

        private String barcode;

        private String unitName;

        private Integer netWeightG;

        private Integer shelfLifeDays;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long salePriceCent;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long marketPriceCent;

        private Integer status;

        private Integer sortOrder;

        private String specKey;

        @ApiModelProperty(value = "规格值ID列表（按规格顺序）")
        @JsonSerialize(contentUsing = ToStringSerializer.class)
        private List<Long> specValueIds = new ArrayList<>();

        @ApiModelProperty(value = "规格组合文本，如 500g / 红色")
        private String specText;

        @ApiModelProperty(value = "SKU专属图片相对路径")
        private String imageUrl;

        @ApiModelProperty(value = "是否已被业务数据（订单/库存/购物车/评价）引用，已引用的SKU仅允许停用")
        private Boolean referenced;
    }

    /**
     * 商品图片
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class ImageVo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long skuId;

        private String imageUrl;

        private String altText;

        private Integer sortOrder;
    }
}
