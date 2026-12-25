package com.ddmc.service.dto.leader;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 新增团长入参（同时创建后台账号与团长档案）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderCreateCommand", description = "新增团长入参")
public class LeaderCreateCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "登录账号")
    private String userName;

    @ApiModelProperty(value = "初始密码")
    private String password;

    @ApiModelProperty(value = "团长姓名")
    private String leaderName;

    @ApiModelProperty(value = "手机号")
    private String phone;

    /**
     * 操作人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;

    /**
     * 操作人账号（用于 sys_user.create_by，由管理端控制器注入）
     */
    private String operatorName;
}
