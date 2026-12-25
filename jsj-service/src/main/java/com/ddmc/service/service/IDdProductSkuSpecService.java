package com.ddmc.service.service;


import com.ddmc.service.model.DdProductSkuSpec;
import com.ddmc.service.dto.DdProductSkuSpecDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * SKU销售规格值关联表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductSkuSpecService extends IService<DdProductSkuSpec> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductSkuSpecDto ddProductSkuSpecDto);
}
