package com.ddmc.service.dto.delivery;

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
 * 配送批次详情（批次基础信息 + 自提点及负责人信息 + 商品汇总清单 + 关联订单清单 + 进度时间）
 */
@Getter
@Setter
@NoArgsConstructor
public class DeliveryBatchDetailVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    private String batchNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 批次状态：0待配送 1配送中 2已收货 */
    private Integer status;

    private String remark;

    private Integer orderCount;

    private Integer totalQuantity;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date createTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date dispatchTime;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date receiveTime;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long receiveLeaderId;

    /** 确认收货团长姓名 */
    private String receiveLeaderName;

    // ==================== 自提点及负责人信息（当前资料，用于配送联系） ====================

    private String pickupPointName;

    private String pickupPointAddress;

    private String pickupPointContactName;

    private String pickupPointContactPhone;

    private String pickupPointBusinessHours;

    /** 自提点状态：0停用 1启用（停用不影响已有批次配送及收货） */
    private Integer pickupPointStatus;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;

    private String leaderName;

    private String leaderPhone;

    private String leaderUserName;

    // ==================== 清单 ====================

    private List<DeliverySkuSummaryVo> skuList = new ArrayList<>();

    private List<DeliveryBatchOrderVo> orders = new ArrayList<>();
}
