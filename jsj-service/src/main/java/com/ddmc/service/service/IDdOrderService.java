package com.ddmc.service.service;


import com.ddmc.service.model.DdOrder;
import com.ddmc.service.dto.DdOrderDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 订单主表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdOrderService extends IService<DdOrder> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdOrderDto ddOrderDto);
}
