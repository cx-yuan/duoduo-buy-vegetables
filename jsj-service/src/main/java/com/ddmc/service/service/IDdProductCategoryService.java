package com.ddmc.service.service;


import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.dto.DdProductCategoryDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品分类表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductCategoryService extends IService<DdProductCategory> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductCategoryDto ddProductCategoryDto);
}
