package com.ddmc.service.dto.mall;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 商品公开评价分页结果（仅未删除且展示状态为显示的评价）
 */
@Getter
@Setter
@NoArgsConstructor
public class MallReviewPageVo {

    private List<MallReviewVo> list = new ArrayList<>();

    private long total;

    private int pageNum;

    private int pageSize;

    private boolean hasMore;

    /** 公开评价总数（仅显示中） */
    private Integer reviewCount;

    /** 公开评价平均分（保留1位小数） */
    private Double reviewAvgScore;
}
