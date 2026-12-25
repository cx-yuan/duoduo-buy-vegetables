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
@ApiModel(value = "DdDeliveryFeedbackDetailResp")
public class DdDeliveryFeedbackDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "配送批次ID")
        private Long batchId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "自提点ID")
        private Long pickupPointId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "反馈团长ID")
        private Long leaderId;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "涉及商品SKU ID")
        private Long skuId;

        @ApiModelProperty(value = "异常类型：1短缺，2破损，3其他", required = true)
        private Integer feedbackType;

        @ApiModelProperty(value = "异常商品数量")
        private Integer quantity;

        @ApiModelProperty(value = "异常说明", required = true)
        private String content;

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

        @ApiModelProperty(value = "逻辑删除：0正常，1删除", required = true)
        private Integer isDelete;

        //=====================自定义字段=====================

        //id
        private List<String> idList;
}
