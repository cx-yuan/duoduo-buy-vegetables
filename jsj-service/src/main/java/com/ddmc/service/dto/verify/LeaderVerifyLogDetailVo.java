package com.ddmc.service.dto.verify;

import com.ddmc.service.dto.delivery.LeaderOrderDetailVo;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 团长端核销记录详情（核销信息 + 订单详情快照，提货码脱敏）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderVerifyLogDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long logId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private String pickupCodeMasked;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date verifyTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    private String leaderName;

    /** 订单详情（订单/商品/自提点快照、金额与业务时间，消费者手机号脱敏） */
    private LeaderOrderDetailVo orderDetail;
}
