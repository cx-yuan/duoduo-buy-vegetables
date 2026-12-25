package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdOrder;
import com.ddmc.service.mapper.DdOrderMapper;
import com.ddmc.service.service.IDdOrderService;
import com.ddmc.service.dto.DdOrderDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 订单主表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdOrderServiceImpl extends ServiceImpl<DdOrderMapper, DdOrder> implements IDdOrderService {

    @Override
    public Long addOrUpdate(DdOrderDto ddOrderDto) {
        if (ddOrderDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdOrder ddOrder = new DdOrder();
        BeanUtils.copyProperties(ddOrderDto, ddOrder);
        if (ddOrderDto.getId() == null) {
            save(ddOrder);
        } else {
            updateById(ddOrder);
        }
        return ddOrder.getId();
    }
}
