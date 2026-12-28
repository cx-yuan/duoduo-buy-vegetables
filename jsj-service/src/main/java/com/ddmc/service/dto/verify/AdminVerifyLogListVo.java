package com.ddmc.service.dto.verify;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台提货核销记录列表行（A13，提货码脱敏展示）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminVerifyLogListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long logId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private String consumerNickname;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    /** 核销团长姓名 */
    private String leaderName;

    private Integer totalQuantity;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;

    /** 提货码（脱敏展示） */
    private String pickupCodeMasked;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date verifyTime;
}
