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
 * 消费者列表行（手机号脱敏展示，不返回OpenID/UnionID等认证信息）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ConsumerListVo", description = "消费者列表行")
public class ConsumerListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "用户ID")
    private Long id;

    @ApiModelProperty(value = "头像")
    private String avatar;

    @ApiModelProperty(value = "昵称")
    private String nickname;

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
}
