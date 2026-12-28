package com.ddmc.service.dto.dashboard;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

/**
 * 按自然日聚合的金额/订单数行（工作台内部查询结果）
 */
@Getter
@Setter
@NoArgsConstructor
public class DailyAmountRow implements Serializable {

    private static final long serialVersionUID = 1L;

    private String statDate;
    private Long amountCent;
    private Long orderCount;
}
