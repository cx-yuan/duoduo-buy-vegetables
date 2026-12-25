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
 * 团长列表查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderListQuery", description = "团长列表查询条件")
public class LeaderListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "团长姓名（模糊匹配）")
    private String leaderName;

    @ApiModelProperty(value = "登录账号（模糊匹配）")
    private String userName;

    @ApiModelProperty(value = "手机号（模糊匹配）")
    private String phone;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;
}
