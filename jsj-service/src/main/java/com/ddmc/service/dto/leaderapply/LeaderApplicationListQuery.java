package com.ddmc.service.dto.leaderapply;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 团长入驻申请列表查询条件（平台管理员）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderApplicationListQuery", description = "团长入驻申请列表查询条件")
public class LeaderApplicationListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "申请人姓名（模糊匹配）")
    private String applicantName;

    @ApiModelProperty(value = "手机号（模糊匹配）")
    private String phone;

    @ApiModelProperty(value = "拟经营自提点名称（模糊匹配）")
    private String pointName;

    @ApiModelProperty(value = "审核状态：0待审核，1通过，2拒绝")
    private Integer auditStatus;

    @ApiModelProperty(value = "申请时间起（yyyy-MM-dd HH:mm:ss）")
    private String beginTime;

    @ApiModelProperty(value = "申请时间止（yyyy-MM-dd HH:mm:ss）")
    private String endTime;
}
