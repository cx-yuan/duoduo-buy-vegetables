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
 * 自提点启停入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "PickupPointStatusCommand", description = "自提点启停入参")
public class PickupPointStatusCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "自提点ID")
    private Long id;

    @ApiModelProperty(value = "目标状态：0停用，1启用")
    private Integer status;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;
}
