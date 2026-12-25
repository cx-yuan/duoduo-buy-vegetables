package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdDeliveryBatchOrder;
import com.ddmc.service.mapper.DdDeliveryBatchOrderMapper;
import com.ddmc.service.service.IDdDeliveryBatchOrderService;
import com.ddmc.service.dto.DdDeliveryBatchOrderDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 配送批次订单关联表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdDeliveryBatchOrderServiceImpl extends ServiceImpl<DdDeliveryBatchOrderMapper, DdDeliveryBatchOrder> implements IDdDeliveryBatchOrderService {

    @Override
    public Long addOrUpdate(DdDeliveryBatchOrderDto ddDeliveryBatchOrderDto) {
        if (ddDeliveryBatchOrderDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdDeliveryBatchOrder ddDeliveryBatchOrder = new DdDeliveryBatchOrder();
        BeanUtils.copyProperties(ddDeliveryBatchOrderDto, ddDeliveryBatchOrder);
        if (ddDeliveryBatchOrderDto.getId() == null) {
            save(ddDeliveryBatchOrder);
        } else {
            updateById(ddDeliveryBatchOrder);
        }
        return ddDeliveryBatchOrder.getId();
    }
}
