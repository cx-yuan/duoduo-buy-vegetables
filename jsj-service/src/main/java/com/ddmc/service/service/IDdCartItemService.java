package com.ddmc.service.service;


import com.ddmc.service.model.DdCartItem;
import com.ddmc.service.dto.DdCartItemDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 购物车明细表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdCartItemService extends IService<DdCartItem> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdCartItemDto ddCartItemDto);
}
