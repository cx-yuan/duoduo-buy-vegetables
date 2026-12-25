package com.ddmc.service.service;


import com.ddmc.service.model.DdDeliveryBatch;
import com.ddmc.service.dto.DdDeliveryBatchDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 配送批次表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdDeliveryBatchService extends IService<DdDeliveryBatch> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdDeliveryBatchDto ddDeliveryBatchDto);
}
