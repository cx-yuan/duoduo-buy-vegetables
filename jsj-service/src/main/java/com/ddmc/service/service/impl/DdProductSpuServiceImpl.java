package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductSpu;
import com.ddmc.service.mapper.DdProductSpuMapper;
import com.ddmc.service.service.IDdProductSpuService;
import com.ddmc.service.dto.DdProductSpuDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品SPU表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductSpuServiceImpl extends ServiceImpl<DdProductSpuMapper, DdProductSpu> implements IDdProductSpuService {

    @Override
    public Long addOrUpdate(DdProductSpuDto ddProductSpuDto) {
        if (ddProductSpuDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductSpu ddProductSpu = new DdProductSpu();
        BeanUtils.copyProperties(ddProductSpuDto, ddProductSpu);
        if (ddProductSpuDto.getId() == null) {
            save(ddProductSpu);
        } else {
            updateById(ddProductSpu);
        }
        return ddProductSpu.getId();
    }
}
