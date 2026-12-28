package com.ddmc.service.dto.refund;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 消费者我的售后记录分页结果
 */
@Getter
@Setter
@NoArgsConstructor
public class RefundPageVo {

    private List<RefundListItemVo> list = new ArrayList<>();

    private long total;

    private int pageNum;

    private int pageSize;

    private boolean hasMore;
}
