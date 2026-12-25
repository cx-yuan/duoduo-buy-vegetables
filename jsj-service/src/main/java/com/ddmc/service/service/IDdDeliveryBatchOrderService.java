package com.ddmc.service.service;


import com.ddmc.service.model.DdDeliveryBatchOrder;
import com.ddmc.service.dto.DdDeliveryBatchOrderDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 配送批次订单关联表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdDeliveryBatchOrderService extends IService<DdDeliveryBatchOrder> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdDeliveryBatchOrderDto ddDeliveryBatchOrderDto);
}
