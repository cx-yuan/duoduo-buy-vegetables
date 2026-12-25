package com.ddmc.service.service;


import com.ddmc.service.model.DdProductStock;
import com.ddmc.service.dto.DdProductStockDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品库存表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductStockService extends IService<DdProductStock> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductStockDto ddProductStockDto);
}
