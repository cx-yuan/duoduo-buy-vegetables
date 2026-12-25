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
@ApiModel(value = "DdProductReviewDetailResp")
public class DdProductReviewDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "订单明细ID")
        private Long orderItemId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "评价用户ID")
        private Long userId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "商品SPU ID")
        private Long spuId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "商品SKU ID")
        private Long skuId;

        @ApiModelProperty(value = "评分：1至5星", required = true)
        private Integer score;

        @ApiModelProperty(value = "评价内容")
        private String content;

        @ApiModelProperty(value = "展示状态：0隐藏，1显示", required = true)
        private Integer status;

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
