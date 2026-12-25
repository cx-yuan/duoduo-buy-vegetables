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
 * 自提点列表查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "PickupPointListQuery", description = "自提点列表查询条件")
public class PickupPointListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "自提点名称（模糊匹配）")
    private String pointName;

    @ApiModelProperty(value = "自提点编码（模糊匹配）")
    private String pointCode;

    @ApiModelProperty(value = "所属地区关键词（省/市/区县模糊匹配）")
    private String regionKeyword;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "负责人（团长ID）")
    private Long leaderId;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;
}
