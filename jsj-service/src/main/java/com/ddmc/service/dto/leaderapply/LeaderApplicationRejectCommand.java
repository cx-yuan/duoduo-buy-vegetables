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
 * 团长入驻申请拒绝入参（平台管理员）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderApplicationRejectCommand", description = "团长入驻申请拒绝入参")
public class LeaderApplicationRejectCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "申请ID")
    private Long id;

    @ApiModelProperty(value = "拒绝原因（必填，同时作为审核意见保存）")
    private String auditRemark;

    /**
     * 审核人ID（由管理端控制器注入，不作为请求字段）
     */
    private Long operatorId;
}
