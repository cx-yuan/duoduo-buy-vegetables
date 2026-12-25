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
 * 自提点新增/编辑入参（平台管理员）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "PickupPointSaveCommand", description = "自提点新增/编辑入参")
public class PickupPointSaveCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "自提点ID，新增为空")
    private Long id;

    @ApiModelProperty(value = "自提点编码")
    private String pointCode;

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

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "负责人（团长ID）")
    private Long leaderId;

    @ApiModelProperty(value = "联系人")
    private String contactName;

    @ApiModelProperty(value = "联系电话")
    private String contactPhone;

    @ApiModelProperty(value = "营业时间")
    private String businessHours;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;
}
