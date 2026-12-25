package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductStock;
import com.ddmc.service.mapper.DdProductStockMapper;
import com.ddmc.service.service.IDdProductStockService;
import com.ddmc.service.dto.DdProductStockDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品库存表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductStockServiceImpl extends ServiceImpl<DdProductStockMapper, DdProductStock> implements IDdProductStockService {

    @Override
    public Long addOrUpdate(DdProductStockDto ddProductStockDto) {
        if (ddProductStockDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductStock ddProductStock = new DdProductStock();
        BeanUtils.copyProperties(ddProductStockDto, ddProductStock);
        if (ddProductStockDto.getId() == null) {
            save(ddProductStock);
        } else {
            updateById(ddProductStock);
        }
        return ddProductStock.getId();
    }
}
