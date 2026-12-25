package com.ddmc.service.dto.leaderapply;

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
 * 团长入驻申请审核通过入参（平台管理员）
 *
 * <p>审核通过时同时创建团长后台账号与自提点；初始密码仅用于创建后台账号，
 * 不落库、不返回、不写入操作日志。</p>
 */
@Getter
@Setter
@ToString(exclude = "password")
@NoArgsConstructor
@ApiModel(value = "LeaderApplicationApproveCommand", description = "团长入驻申请审核通过入参")
public class LeaderApplicationApproveCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "申请ID")
    private Long id;

    @ApiModelProperty(value = "团长后台登录账号")
    private String userName;

    @ApiModelProperty(value = "初始密码（仅用于创建后台账号，不保存明文）")
    private String password;

    @ApiModelProperty(value = "自提点编码")
    private String pointCode;

    @ApiModelProperty(value = "营业时间")
    private String businessHours;

    @ApiModelProperty(value = "自提点联系人")
    private String contactName;

    @ApiModelProperty(value = "自提点联系电话")
    private String contactPhone;

    @ApiModelProperty(value = "审核意见（选填）")
    private String auditRemark;

    /**
     * 审核人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;

    /**
     * 审核人账号（用于 sys_user.create_by / 自提点 create_by 的审计，由管理端控制器注入）
     */
    private String operatorName;
}
