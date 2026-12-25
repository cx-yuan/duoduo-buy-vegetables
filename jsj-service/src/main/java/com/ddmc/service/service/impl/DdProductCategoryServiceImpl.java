package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.mapper.DdProductCategoryMapper;
import com.ddmc.service.service.IDdProductCategoryService;
import com.ddmc.service.dto.DdProductCategoryDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品分类表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductCategoryServiceImpl extends ServiceImpl<DdProductCategoryMapper, DdProductCategory> implements IDdProductCategoryService {

    @Override
    public Long addOrUpdate(DdProductCategoryDto ddProductCategoryDto) {
        if (ddProductCategoryDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductCategory ddProductCategory = new DdProductCategory();
        BeanUtils.copyProperties(ddProductCategoryDto, ddProductCategory);
        if (ddProductCategoryDto.getId() == null) {
            save(ddProductCategory);
        } else {
            updateById(ddProductCategory);
        }
        return ddProductCategory.getId();
    }
}
