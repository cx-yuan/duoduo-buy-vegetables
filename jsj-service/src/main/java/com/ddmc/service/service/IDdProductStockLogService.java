package com.ddmc.service.service;


import com.ddmc.service.model.DdProductStockLog;
import com.ddmc.service.dto.DdProductStockLogDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 库存变动流水表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductStockLogService extends IService<DdProductStockLog> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductStockLogDto ddProductStockLogDto);
}
