package com.ddmc.service.service;


import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.dto.DdProductSpuDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品SPU表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductSpuService extends IService<DdProductSpu> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductSpuDto ddProductSpuDto);
}
