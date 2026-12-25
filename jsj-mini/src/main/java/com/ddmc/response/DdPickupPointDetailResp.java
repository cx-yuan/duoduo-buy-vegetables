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
@ApiModel(value = "DdPickupPointDetailResp")
public class DdPickupPointDetailResp implements Serializable {
        //表字段
        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "主键")
        private Long id;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "团长ID")
        private Long leaderId;

        @ApiModelProperty(value = "自提点编码", required = true)
        private String pointCode;

        @ApiModelProperty(value = "自提点名称", required = true)
        private String pointName;

        @ApiModelProperty(value = "省份", required = true)
        private String province;

        @ApiModelProperty(value = "城市", required = true)
        private String city;

        @ApiModelProperty(value = "区县", required = true)
        private String district;

        @ApiModelProperty(value = "详细地址", required = true)
        private String address;

        @ApiModelProperty(value = "联系人", required = true)
        private String contactName;

        @ApiModelProperty(value = "联系电话", required = true)
        private String contactPhone;

        @ApiModelProperty(value = "营业时间")
        private String businessHours;

        @ApiModelProperty(value = "状态：0停用，1启用", required = true)
        private Integer status;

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
