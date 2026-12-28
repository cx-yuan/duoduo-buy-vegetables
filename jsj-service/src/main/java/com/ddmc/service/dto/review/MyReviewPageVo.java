package com.ddmc.service.dto.review;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * 我的评价分页结果
 */
@Getter
@Setter
@NoArgsConstructor
public class MyReviewPageVo {

    private List<MyReviewItemVo> list = new ArrayList<>();

    private long total;

    private int pageNum;

    private int pageSize;

    private boolean hasMore;
}
