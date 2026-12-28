package com.ddmc.service.dto.refund;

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
 * 团长端售后记录列表行（L07，只读，消费者信息脱敏）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderRefundListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundId;

    private String refundNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long orderId;

    private String orderNo;

    private String consumerNickname;

    /** 消费者手机号（服务层脱敏） */
    private String consumerPhone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;

    private String reason;

    private String auditRemark;

    /** 退款状态：0待审核 1待退款 2审核拒绝 3已退款 */
    private Integer status;

    private Integer orderStatus;

    private Integer payStatus;

    private Integer totalQuantity;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date auditTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date refundTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    /** 退款进度等待原因 */
    private String waitReason;

    private List<OrderItemVo> items = new ArrayList<>();
}
