package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台配送异常反馈详情（A12：批次信息、自提点信息、反馈团长信息、涉及商品信息、异常反馈信息）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminFeedbackDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long feedbackId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    private String batchNo;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 批次状态：0待配送 1配送中 2已收货 */
    private Integer batchStatus;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date dispatchTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date receiveTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    private String pickupPointAddress;

    private String pickupPointContactName;

    private String pickupPointContactPhone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    private String leaderName;

    private String leaderPhone;

    private String leaderUserName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    private String spuName;

    private String skuName;

    private String specText;

    private String unitName;

    private String imageUrl;

    /** 应配送数量（该批次订单明细快照合计） */
    private Integer deliverQuantity;

    /** 该商品已反馈短缺+破损累计数量 */
    private Integer abnormalQuantity;

    private Integer feedbackType;

    private Integer quantity;

    private String content;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
