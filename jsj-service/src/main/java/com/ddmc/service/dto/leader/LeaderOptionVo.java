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
 * 团长下拉选项（自提点负责人选择用）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderOptionVo", description = "团长下拉选项")
public class LeaderOptionVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "团长ID")
    private Long id;

    @ApiModelProperty(value = "团长姓名")
    private String leaderName;

    @ApiModelProperty(value = "登录账号")
    private String userName;

    @ApiModelProperty(value = "手机号")
    private String phone;

    @ApiModelProperty(value = "状态：0停用，1启用")
    private Integer status;
}
