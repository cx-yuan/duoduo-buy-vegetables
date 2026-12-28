package com.ddmc.service.dto.verify;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 订单涉及商品的配送异常提醒（来自所属批次真实异常反馈记录，仅作提醒，不代表本订单实际缺货）
 */
@Getter
@Setter
@NoArgsConstructor
public class PickupVerifyFeedbackRemindVo {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long skuId;

    private String spuName;

    private String skuName;

    private String specText;

    /** 该批次该商品累计短缺反馈数量 */
    private Integer shortageQuantity;

    /** 该批次该商品累计破损反馈数量 */
    private Integer damageQuantity;

    /** 该批次该商品累计其他异常反馈数量 */
    private Integer otherQuantity;
}
