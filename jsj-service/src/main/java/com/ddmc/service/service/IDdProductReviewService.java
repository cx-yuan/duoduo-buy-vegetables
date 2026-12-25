package com.ddmc.service.service;


import com.ddmc.service.model.DdProductReview;
import com.ddmc.service.dto.DdProductReviewDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品评价表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductReviewService extends IService<DdProductReview> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductReviewDto ddProductReviewDto);
}
