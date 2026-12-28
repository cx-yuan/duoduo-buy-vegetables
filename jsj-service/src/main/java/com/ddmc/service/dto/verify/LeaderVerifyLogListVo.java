package com.ddmc.service.dto.verify;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 团长端核销记录列表行（提货码脱敏展示）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderVerifyLogListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long logId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private String consumerNickname;

    /** 消费者手机号（服务层脱敏） */
    private String consumerPhone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    /** 提货码（脱敏展示） */
    private String pickupCodeMasked;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date verifyTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    /** 实际核销团长姓名 */
    private String leaderName;
}
