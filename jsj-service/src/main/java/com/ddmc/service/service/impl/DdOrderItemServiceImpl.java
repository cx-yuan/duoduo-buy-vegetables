package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.mapper.DdOrderItemMapper;
import com.ddmc.service.service.IDdOrderItemService;
import com.ddmc.service.dto.DdOrderItemDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 订单明细表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdOrderItemServiceImpl extends ServiceImpl<DdOrderItemMapper, DdOrderItem> implements IDdOrderItemService {

    @Override
    public Long addOrUpdate(DdOrderItemDto ddOrderItemDto) {
        if (ddOrderItemDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdOrderItem ddOrderItem = new DdOrderItem();
        BeanUtils.copyProperties(ddOrderItemDto, ddOrderItem);
        if (ddOrderItemDto.getId() == null) {
            save(ddOrderItem);
        } else {
            updateById(ddOrderItem);
        }
        return ddOrderItem.getId();
    }
}
