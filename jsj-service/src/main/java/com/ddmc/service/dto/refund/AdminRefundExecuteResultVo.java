package com.ddmc.service.dto.refund;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台模拟退款执行结果
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminRefundExecuteResultVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private Integer status;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date refundTime;

    private Integer orderStatus;

    private Integer payStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    /** 是否按规则返还了可售库存 */
    private Boolean stockReturned;

    /** 是否为重复退款请求的幂等返回 */
    private Boolean alreadyRefunded;

    private String message;
}
