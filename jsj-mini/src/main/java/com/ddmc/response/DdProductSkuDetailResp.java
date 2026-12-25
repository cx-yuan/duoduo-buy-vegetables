package com.ddmc.response;

import io.swagger.annotations.ApiModel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import io.swagger.annotations.ApiModelProperty;
import org.springframework.format.annotation.DateTimeFormat;
import com.fasterxml.jackson.annotation.JsonFormat;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;

/**
 *
 * @author 
 * @since 2026-12-25
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "DdProductSkuDetailResp")
public class DdProductSkuDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "所属SPUID")
        private Long spuId;

        @ApiModelProperty(value = "SKU编码", required = true)
        private String skuCode;

        @ApiModelProperty(value = "SKU名称", required = true)
        private String skuName;

        @ApiModelProperty(value = "商品条码")
        private String barcode;

        @ApiModelProperty(value = "规格组合键", required = true)
        private String specKey;

        @ApiModelProperty(value = "销售单位", required = true)
        private String unitName;

        @ApiModelProperty(value = "净重（克）")
        private Integer netWeightG;

        @ApiModelProperty(value = "保质期（天）")
        private Integer shelfLifeDays;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "目录售价（分）")
        private Long salePriceCent;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "参考价（分）")
        private Long marketPriceCent;

        @ApiModelProperty(value = "状态：0停用，1启用", required = true)
        private Integer status;

        @ApiModelProperty(value = "排序", required = true)
        private Integer sortOrder;

        @ApiModelProperty(value = "乐观锁版本号", required = true)
        private Integer version;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "创建人")
        private Long createBy;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "更新人")
        private Long updateBy;

        @ApiModelProperty(value = "创建时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date createTime;

        @ApiModelProperty(value = "更新时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date updateTime;

        @ApiModelProperty(value = "逻辑删除：0未删除，1已删除", required = true)
        private Integer isDelete;

        //=====================自定义字段=====================

        //id
        private List<String> idList;
}
