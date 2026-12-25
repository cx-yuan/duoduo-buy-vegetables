package com.ddmc.service.dto.leaderapply;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;
import java.util.Date;

/**
 * 消费者端「我的入驻申请」记录（含审核通过后关联的自提点与团长后台登录账号）
 *
 * <p>不返回初始密码、密码哈希等敏感数据。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "MyLeaderApplicationVo", description = "我的团长入驻申请记录")
public class MyLeaderApplicationVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "申请ID")
    private Long id;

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

    @ApiModelProperty(value = "详细地址")
    private String address;

    @ApiModelProperty(value = "完整地址")
    private String fullAddress;

    @ApiModelProperty(value = "申请说明")
    private String applyRemark;

    @ApiModelProperty(value = "审核状态：0待审核，1通过，2拒绝")
    private Integer auditStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "申请时间")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "审核时间")
    private Date auditTime;

    @ApiModelProperty(value = "审核意见（拒绝时为拒绝原因）")
    private String auditRemark;

    // ==================== 审核通过后关联信息 ====================

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "关联团长档案ID")
    private Long leaderId;

    @ApiModelProperty(value = "团长姓名")
    private String approvedLeaderName;

    @ApiModelProperty(value = "本人团长后台登录账号")
    private String approvedLeaderUserName;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "关联自提点ID")
    private Long pickupPointId;

    @ApiModelProperty(value = "自提点编码")
    private String approvedPointCode;

    @ApiModelProperty(value = "自提点名称")
    private String approvedPointName;

    @ApiModelProperty(value = "自提点省份")
    private String approvedPointProvince;

    @ApiModelProperty(value = "自提点城市")
    private String approvedPointCity;

    @ApiModelProperty(value = "自提点区县")
    private String approvedPointDistrict;

    @ApiModelProperty(value = "自提点详细地址")
    private String approvedPointAddress;

    @ApiModelProperty(value = "自提点完整地址")
    private String approvedPointFullAddress;

    @ApiModelProperty(value = "自提点联系人")
    private String approvedContactName;

    @ApiModelProperty(value = "自提点联系电话")
    private String approvedContactPhone;

    @ApiModelProperty(value = "自提点营业时间")
    private String approvedBusinessHours;

    @ApiModelProperty(value = "自提点状态：0停用，1启用")
    private Integer approvedPointStatus;
}
