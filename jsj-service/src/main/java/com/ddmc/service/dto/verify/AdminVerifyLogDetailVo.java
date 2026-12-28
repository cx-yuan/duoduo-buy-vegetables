package com.ddmc.service.dto.verify;

import com.ddmc.service.dto.order.AdminOrderDetailVo;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台提货核销记录详情（核销信息 + 核销团长信息 + 订单/消费者/商品/自提点快照及业务时间）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminVerifyLogDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long logId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    /** 提货码（脱敏展示） */
    private String pickupCodeMasked;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date verifyTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    /** 核销团长姓名 */
    private String leaderName;

    private String leaderPhone;

    /** 核销团长后台登录账号 */
    private String leaderUserName;

    /** 订单详情（订单快照、消费者信息、商品明细、自提点快照及业务时间） */
    private AdminOrderDetailVo orderDetail;
}
