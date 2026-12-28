package com.ddmc.service.dto.feedback;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 团长可反馈异常的配送批次选项（仅本人所属自提点，配送中/已收货）
 */
@Getter
@Setter
@NoArgsConstructor
public class FeedbackBatchOptionVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long batchId;

    private String batchNo;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long pickupPointId;

    private String pickupPointName;

    /** 预计提货日期（yyyy-MM-dd） */
    private String pickupDate;

    /** 批次状态：1配送中 2已收货 */
    private Integer status;
}
