package com.ddmc.service.dto.order;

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
 * 后台订单详情（订单快照 + 消费者信息，手机号脱敏）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "AdminOrderDetailVo", description = "后台订单详情")
public class AdminOrderDetailVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty(value = "订单详情（全部为下单时快照）")
    private OrderDetailVo order;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "消费者用户ID")
    private Long consumerId;

    @ApiModelProperty(value = "消费者昵称")
    private String consumerNickname;

    @ApiModelProperty(value = "消费者手机号（脱敏）")
    private String consumerPhone;

    @ApiModelProperty(value = "消费者头像")
    private String consumerAvatar;

    @ApiModelProperty(value = "消费者账号状态：0禁用 1正常")
    private Integer consumerStatus;
}
