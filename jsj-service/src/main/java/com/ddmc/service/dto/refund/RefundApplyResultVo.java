package com.ddmc.service.dto.refund;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 消费者退款申请提交结果
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundApplyResultVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    private Integer status;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
