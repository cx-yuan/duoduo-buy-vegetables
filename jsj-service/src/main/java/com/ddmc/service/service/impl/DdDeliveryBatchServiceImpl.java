package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdDeliveryBatch;
import com.ddmc.service.mapper.DdDeliveryBatchMapper;
import com.ddmc.service.service.IDdDeliveryBatchService;
import com.ddmc.service.dto.DdDeliveryBatchDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 配送批次表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdDeliveryBatchServiceImpl extends ServiceImpl<DdDeliveryBatchMapper, DdDeliveryBatch> implements IDdDeliveryBatchService {

    @Override
    public Long addOrUpdate(DdDeliveryBatchDto ddDeliveryBatchDto) {
        if (ddDeliveryBatchDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdDeliveryBatch ddDeliveryBatch = new DdDeliveryBatch();
        BeanUtils.copyProperties(ddDeliveryBatchDto, ddDeliveryBatch);
        if (ddDeliveryBatchDto.getId() == null) {
            save(ddDeliveryBatch);
        } else {
            updateById(ddDeliveryBatch);
        }
        return ddDeliveryBatch.getId();
    }
}
