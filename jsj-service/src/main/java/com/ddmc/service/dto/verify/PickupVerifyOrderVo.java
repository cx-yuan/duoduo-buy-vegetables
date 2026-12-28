package com.ddmc.service.dto.verify;

import com.ddmc.service.dto.order.OrderItemVo;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 团长提货码查询结果（待核销订单信息，只读）
 */
@Getter
@Setter
@NoArgsConstructor
public class PickupVerifyOrderVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    /** 消费者昵称 */
    private String consumerNickname;

    /** 消费者手机号（脱敏） */
    private String consumerPhone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    private String pickupPointAddress;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    /** 订单状态（查询仅返回待自提3） */
    private Integer orderStatus;

    /** 到货时间（自提点收货时间） */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date receiveTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date payTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    private List<OrderItemVo> items = new ArrayList<>();

    /**
     * 订单涉及商品的配送异常提醒（来自所属批次真实异常反馈记录，仅作提醒，不作为禁止核销依据）
     */
    private List<PickupVerifyFeedbackRemindVo> feedbackReminders = new ArrayList<>();
}
