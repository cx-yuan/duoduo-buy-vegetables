package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.mapper.DdProductSkuMapper;
import com.ddmc.service.service.IDdProductSkuService;
import com.ddmc.service.dto.DdProductSkuDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品SKU表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductSkuServiceImpl extends ServiceImpl<DdProductSkuMapper, DdProductSku> implements IDdProductSkuService {

    @Override
    public Long addOrUpdate(DdProductSkuDto ddProductSkuDto) {
        if (ddProductSkuDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductSku ddProductSku = new DdProductSku();
        BeanUtils.copyProperties(ddProductSkuDto, ddProductSku);
        if (ddProductSkuDto.getId() == null) {
            save(ddProductSku);
        } else {
            updateById(ddProductSku);
        }
        return ddProductSku.getId();
    }
}
