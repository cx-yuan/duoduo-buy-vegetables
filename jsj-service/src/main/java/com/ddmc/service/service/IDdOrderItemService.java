package com.ddmc.service.service;


import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.dto.DdOrderItemDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 订单明细表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdOrderItemService extends IService<DdOrderItem> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdOrderItemDto ddOrderItemDto);
}
