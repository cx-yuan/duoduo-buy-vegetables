package com.ddmc.service.service;


import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.dto.DdProductSkuDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品SKU表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductSkuService extends IService<DdProductSku> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductSkuDto ddProductSkuDto);
}
