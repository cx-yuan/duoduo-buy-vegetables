package com.ddmc.service.dto.leaderapply;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/**
 * 消费者提交团长入驻申请入参
 *
 * <p>仅包含申请人可填写的业务字段，审核状态、审核人、审核时间、团长ID、自提点ID等管理字段
 * 一律由服务端维护，不接受前端传入。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderApplicationSubmitCommand", description = "团长入驻申请提交入参")
public class LeaderApplicationSubmitCommand implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "申请人姓名")
    private String applicantName;

    @ApiModelProperty(value = "联系电话")
    private String phone;

    @ApiModelProperty(value = "拟经营自提点名称")
    private String pointName;

    @ApiModelProperty(value = "省份")
    private String province;

    @ApiModelProperty(value = "城市")
    private String city;

    @ApiModelProperty(value = "区县")
    private String district;

    @ApiModelProperty(value = "拟经营自提点详细地址")
    private String address;

    @ApiModelProperty(value = "申请说明")
    private String applyRemark;
}
