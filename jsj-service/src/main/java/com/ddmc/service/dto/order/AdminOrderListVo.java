package com.ddmc.service.dto.order;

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
 * 后台订单列表行（消费者手机号脱敏展示）
 */
@Getter
@Setter
@ToString
@NoArgsConstructor
@ApiModel(value = "AdminOrderListVo", description = "后台订单列表行")
public class AdminOrderListVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "订单ID")
    private Long orderId;

    @ApiModelProperty(value = "订单编号")
    private String orderNo;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "消费者用户ID")
    private Long userId;

    @ApiModelProperty(value = "消费者昵称")
    private String consumerNickname;

    @ApiModelProperty(value = "消费者手机号（脱敏）")
    private String consumerPhone;

    @ApiModelProperty(value = "消费者头像")
    private String consumerAvatar;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "自提点ID")
    private Long pickupPointId;

    @ApiModelProperty(value = "自提点名称快照")
    private String pickupPointName;

    @ApiModelProperty(value = "商品总数量")
    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "订单总金额（分，字符串传输）")
    private Long totalAmountCent;

    @JsonSerialize(using = ToStringSerializer.class)
    @ApiModelProperty(value = "实际支付金额（分，字符串传输）")
    private Long paidAmountCent;

    @ApiModelProperty(value = "订单状态：0待支付 1待配送 2配送中 3待自提 4已完成 5已取消 6已退款")
    private Integer orderStatus;

    @ApiModelProperty(value = "支付状态：0未支付 1已支付 2已退款")
    private Integer payStatus;

    @ApiModelProperty(value = "预计提货日期（yyyy-MM-dd）")
    private String pickupDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @ApiModelProperty(value = "下单时间")
    private Date createTime;
}
