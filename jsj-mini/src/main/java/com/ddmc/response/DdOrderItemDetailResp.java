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
@ApiModel(value = "DdOrderItemDetailResp")
public class DdOrderItemDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "订单ID")
        private Long orderId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "商品SPU ID")
        private Long spuId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "商品SKU ID")
        private Long skuId;

        @ApiModelProperty(value = "商品名称快照", required = true)
        private String spuName;

        @ApiModelProperty(value = "SKU名称快照", required = true)
        private String skuName;

        @ApiModelProperty(value = "商品规格快照")
        private String specText;

        @ApiModelProperty(value = "销售单位快照", required = true)
        private String unitName;

        @ApiModelProperty(value = "商品图片快照")
        private String imageUrl;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "成交单价（分）")
        private Long unitPriceCent;

        @ApiModelProperty(value = "购买数量", required = true)
        private Integer quantity;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "明细金额（分）")
        private Long amountCent;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "后台创建人")
        private Long createBy;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "后台更新人")
        private Long updateBy;

        @ApiModelProperty(value = "创建时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date createTime;

        @ApiModelProperty(value = "更新时间")
        @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private Date updateTime;

        @ApiModelProperty(value = "逻辑删除：0正常，1删除", required = true)
        private Integer isDelete;

        //=====================自定义字段=====================

        //id
        private List<String> idList;
}
