package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductReview;
import com.ddmc.service.mapper.DdProductReviewMapper;
import com.ddmc.service.service.IDdProductReviewService;
import com.ddmc.service.dto.DdProductReviewDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品评价表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductReviewServiceImpl extends ServiceImpl<DdProductReviewMapper, DdProductReview> implements IDdProductReviewService {

    @Override
    public Long addOrUpdate(DdProductReviewDto ddProductReviewDto) {
        if (ddProductReviewDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductReview ddProductReview = new DdProductReview();
        BeanUtils.copyProperties(ddProductReviewDto, ddProductReview);
        if (ddProductReviewDto.getId() == null) {
            save(ddProductReview);
        } else {
            updateById(ddProductReview);
        }
        return ddProductReview.getId();
    }
}
