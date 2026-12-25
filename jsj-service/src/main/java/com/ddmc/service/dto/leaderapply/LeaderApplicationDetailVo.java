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
import java.time.LocalDateTime;
import java.util.Date;

/**
 * 团长入驻申请详情（平台管理员审核详情）
 *
 * <p>包含完整申请信息、消费者基本信息、审核记录以及审核通过后关联的团长与自提点信息；
 * 不包含任何密码/密码哈希等敏感数据。</p>
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "LeaderApplicationDetailVo", description = "团长入驻申请详情")
public class LeaderApplicationDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    // ==================== 申请信息 ====================

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "申请ID")
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "申请人移动端用户ID")
    private Long userId;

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

    @ApiModelProperty(value = "申请说明")
    private String applyRemark;

    @ApiModelProperty(value = "审核状态：0待审核，1通过，2拒绝")
    private Integer auditStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "审核人后台用户ID")
    private Long auditBy;

    @ApiModelProperty(value = "审核人登录账号")
    private String auditByName;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "审核时间")
    private Date auditTime;

    @ApiModelProperty(value = "审核意见")
    private String auditRemark;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "审核通过后关联的团长档案ID（dd_leader.id）")
    private Long leaderId;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "审核通过后关联的自提点ID")
    private Long pickupPointId;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "申请时间")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "更新时间")
    private Date updateTime;

    // ==================== 关联信息（服务层填充） ====================

    @ApiModelProperty(value = "消费者基本信息")
    private ConsumerInfo consumer;

    @ApiModelProperty(value = "审核通过后关联的团长信息")
    private LeaderInfo approvedLeader;

    @ApiModelProperty(value = "审核通过后关联的自提点信息")
    private PickupPointInfo approvedPickupPoint;

    /**
     * 消费者基本信息（手机号脱敏，不含认证 Token / OpenID / UnionID）
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class ConsumerInfo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long userId;

        private String nickname;

        private String avatar;

        @ApiModelProperty(value = "手机号（脱敏）")
        private String phone;

        @ApiModelProperty(value = "账号状态：0禁用，1正常")
        private Integer status;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private LocalDateTime registerTime;

        @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
        private LocalDateTime lastActiveTime;
    }

    /**
     * 关联团长信息（含后台登录账号，不含密码）
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class LeaderInfo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long leaderId;

        private String leaderName;

        private String phone;

        @ApiModelProperty(value = "后台登录账号")
        private String userName;

        @ApiModelProperty(value = "团长状态：0停用，1启用")
        private Integer status;
    }

    /**
     * 关联自提点信息
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class PickupPointInfo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        private Long pickupPointId;

        private String pointCode;

        private String pointName;

        private String province;

        private String city;

        private String district;

        private String address;

        private String fullAddress;

        private String contactName;

        private String contactPhone;

        private String businessHours;

        @ApiModelProperty(value = "自提点状态：0停用，1启用")
        private Integer status;
    }
}
