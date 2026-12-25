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
 * 消费者选择常用自提点入参
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "PickupPointSelectCommand", description = "消费者选择常用自提点入参")
public class PickupPointSelectCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "自提点ID")
    private Long pickupPointId;
}
