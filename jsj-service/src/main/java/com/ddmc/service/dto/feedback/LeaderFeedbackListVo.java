package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * 团长端配送异常反馈记录列表行（L06）
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderFeedbackListVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long feedbackId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    private String batchNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    /** 商品名称快照（未选择商品时为空） */
    private String spuName;

    private String skuName;

    private String specText;

    private String unitName;

    private String imageUrl;

    /** 应配送数量（该批次订单明细快照合计） */
    private Integer deliverQuantity;

    /** 异常类型：1短缺 2破损 3其他 */
    private Integer feedbackType;

    /** 异常数量（其他异常可为空） */
    private Integer quantity;

    /** 异常说明 */
    private String content;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    /** 反馈团长姓名 */
    private String leaderName;

    /** 反馈时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;
}
