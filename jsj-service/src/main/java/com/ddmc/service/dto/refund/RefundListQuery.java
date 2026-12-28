package com.ddmc.service.dto.refund;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 消费者我的售后记录查询条件
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundListQuery {

    /** 退款状态：0待审核 1待退款 2审核拒绝 3已退款（为空查全部） */
    private Integer status;

    private Integer pageNum;

    private Integer pageSize;
}
