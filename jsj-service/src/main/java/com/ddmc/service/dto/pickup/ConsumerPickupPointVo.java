package com.ddmc.service.dto.pickup;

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
 * 消费者端自提点（列表项 / 当前已选）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ConsumerPickupPointVo", description = "消费者端自提点")
public class ConsumerPickupPointVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "自提点ID")
    private Long pickupPointId;

    @ApiModelProperty(value = "自提点名称")
    private String pointName;

    @ApiModelProperty(value = "省份")
    private String province;

    @ApiModelProperty(value = "城市")
    private String city;

    @ApiModelProperty(value = "区县")
    private String district;

    @ApiModelProperty(value = "详细地址")
    private String address;

    @ApiModelProperty(value = "完整地址")
    private String fullAddress;

    @ApiModelProperty(value = "联系人")
    private String contactName;

    @ApiModelProperty(value = "联系电话")
    private String contactPhone;

    @ApiModelProperty(value = "营业时间")
    private String businessHours;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;

    @ApiModelProperty(value = "是否可用（未删除、已启用且所属团长有效）")
    private Boolean available;

    @ApiModelProperty(value = "是否为当前用户已选常用自提点")
    private Boolean selected;
}
