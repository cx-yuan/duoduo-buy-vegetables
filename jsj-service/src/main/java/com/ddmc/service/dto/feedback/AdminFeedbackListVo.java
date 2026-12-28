package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 后台配送异常反馈列表行（A12）
 */
@Getter
@Setter
@NoArgsConstructor
public class AdminFeedbackListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long feedbackId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    private String batchNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    private String leaderName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    private String spuName;

    private String skuName;

    private String specText;

    private String unitName;

    private String imageUrl;

    /** 应配送数量（该批次订单明细快照合计） */
    private Integer deliverQuantity;

    private Integer feedbackType;

    private Integer quantity;

    private String content;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
