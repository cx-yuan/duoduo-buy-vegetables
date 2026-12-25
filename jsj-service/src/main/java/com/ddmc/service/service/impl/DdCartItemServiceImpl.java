package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdCartItem;
import com.ddmc.service.mapper.DdCartItemMapper;
import com.ddmc.service.service.IDdCartItemService;
import com.ddmc.service.dto.DdCartItemDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 购物车明细表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdCartItemServiceImpl extends ServiceImpl<DdCartItemMapper, DdCartItem> implements IDdCartItemService {

    @Override
    public Long addOrUpdate(DdCartItemDto ddCartItemDto) {
        if (ddCartItemDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdCartItem ddCartItem = new DdCartItem();
        BeanUtils.copyProperties(ddCartItemDto, ddCartItem);
        if (ddCartItemDto.getId() == null) {
            save(ddCartItem);
        } else {
            updateById(ddCartItem);
        }
        return ddCartItem.getId();
    }
}
