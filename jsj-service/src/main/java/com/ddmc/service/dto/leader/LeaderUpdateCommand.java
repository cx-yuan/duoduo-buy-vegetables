package com.ddmc.service.dto.leader;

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
 * 团长信息维护入参（仅允许修改姓名与手机号）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderUpdateCommand", description = "团长信息维护入参")
public class LeaderUpdateCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "团长ID")
    private Long id;

    @ApiModelProperty(value = "团长姓名")
    private String leaderName;

    @ApiModelProperty(value = "手机号")
    private String phone;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;

    /**
     * 操作人账号（用于 sys_user.update_by，由管理端控制器注入）
     */
    private String operatorName;
}
