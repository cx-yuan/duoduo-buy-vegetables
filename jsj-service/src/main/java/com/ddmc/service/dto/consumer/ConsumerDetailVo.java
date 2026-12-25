package com.ddmc.service.dto.consumer;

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

/**
 * 消费者详情（只读；手机号脱敏；不包含登录Token、验证码、OpenID、UnionID等敏感认证信息）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ConsumerDetailVo", description = "消费者详情")
public class ConsumerDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "用户ID")
    private Long id;

    @ApiModelProperty(value = "头像")
    private String avatar;

    @ApiModelProperty(value = "昵称")
    private String nickname;

    @ApiModelProperty(value = "个人简介")
    private String bio;

    @ApiModelProperty(value = "手机号（脱敏）")
    private String phone;

    @ApiModelProperty(value = "注册来源：1后台创建，2手机号注册，3微信小程序，4微信公众号，5邮箱注册")
    private Integer sourceType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "注册时间")
    private LocalDateTime registerTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "最后活跃时间")
    private LocalDateTime lastActiveTime;

    @ApiModelProperty(value = "账号状态：0禁用，1正常")
    private Integer status;

    @ApiModelProperty(value = "常用自提点，未设置时为空")
    private PickupPointVo pickupPoint;

    /**
     * 常用自提点信息
     */
    @Getter
    @Setter
    @ToString
    @NoArgsConstructor
    public static class PickupPointVo implements Serializable {

        private static final long serialVersionUID = 1L;

        @JsonSerialize(using = ToStringSerializer.class)
        @ApiModelProperty(value = "自提点ID")
        private Long pickupPointId;

        @ApiModelProperty(value = "自提点编码")
        private String pointCode;

        @ApiModelProperty(value = "自提点名称")
        private String pointName;

        @ApiModelProperty(value = "省份")
        private String province;

        @ApiModelProperty(value = "城市")
        private String city;

        @ApiModelProperty(value = "区县")
        private String district;

        @ApiModelProperty(value = "详细地址")
        private String address;

        @ApiModelProperty(value = "联系人")
        private String contactName;

        @ApiModelProperty(value = "联系电话")
        private String contactPhone;

        @ApiModelProperty(value = "营业时间")
        private String businessHours;

        @ApiModelProperty(value = "自提点状态：0停用，1启用")
        private Integer status;
    }
}
