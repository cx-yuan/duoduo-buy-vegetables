package com.ddmc.service.dto.verify;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 团长确认核销结果（含重复核销幂等返回）
 */
@Getter
@Setter
@NoArgsConstructor
public class PickupVerifyResultVo {

    /** 核销成功 */
    public static final int VERIFY_STATUS_SUCCESS = 1;
    /** 订单此前已核销（幂等返回原核销记录） */
    public static final int VERIFY_STATUS_ALREADY = 2;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    /** 1=本次核销成功，2=该订单已核销（返回原核销时间，不重复生成记录） */
    private Integer verifyStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date verifyTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    /** 核销团长姓名（重复核销时为原核销团长，不覆盖） */
    private String leaderName;

    private String message;
}
