package com.ddmc.service.dto.review;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 我的评价查询条件
 */
@Getter
@Setter
@NoArgsConstructor
public class MyReviewQuery {

    private Integer pageNum;

    private Integer pageSize;
}
