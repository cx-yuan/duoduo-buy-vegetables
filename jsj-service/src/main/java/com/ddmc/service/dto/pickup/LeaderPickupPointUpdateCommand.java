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
 * 团长维护自提点联系方式入参（L02：仅允许修改联系人、联系电话、营业时间）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderPickupPointUpdateCommand", description = "团长维护自提点联系方式入参")
public class LeaderPickupPointUpdateCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "自提点ID")
    private Long pickupPointId;

    @ApiModelProperty(value = "联系人")
    private String contactName;

    @ApiModelProperty(value = "联系电话")
    private String contactPhone;

    @ApiModelProperty(value = "营业时间")
    private String businessHours;

    /**
     * 当前登录后台账号ID（sys_user.user_id，由控制器注入，不信任前端传入）
     */
    private Long operatorId;
}
