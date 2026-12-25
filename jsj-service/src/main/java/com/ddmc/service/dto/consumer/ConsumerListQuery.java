package com.ddmc.service.dto.consumer;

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
 * 消费者列表查询条件
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "ConsumerListQuery", description = "消费者列表查询条件")
public class ConsumerListQuery implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "用户ID")
    private Long userId;

    @ApiModelProperty(value = "用户昵称（模糊匹配）")
    private String nickname;

    @ApiModelProperty(value = "手机号（模糊匹配）")
    private String phone;

    @ApiModelProperty(value = "注册来源：1后台创建，2手机号注册，3微信小程序，4微信公众号，5邮箱注册")
    private Integer sourceType;

    @ApiModelProperty(value = "账号状态：0禁用，1正常")
    private Integer status;

    @ApiModelProperty(value = "注册时间起（yyyy-MM-dd HH:mm:ss）")
    private String beginTime;

    @ApiModelProperty(value = "注册时间止（yyyy-MM-dd HH:mm:ss）")
    private String endTime;
}
