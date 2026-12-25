package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductSkuSpec;
import com.ddmc.service.mapper.DdProductSkuSpecMapper;
import com.ddmc.service.service.IDdProductSkuSpecService;
import com.ddmc.service.dto.DdProductSkuSpecDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * SKU销售规格值关联表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductSkuSpecServiceImpl extends ServiceImpl<DdProductSkuSpecMapper, DdProductSkuSpec> implements IDdProductSkuSpecService {

    @Override
    public Long addOrUpdate(DdProductSkuSpecDto ddProductSkuSpecDto) {
        if (ddProductSkuSpecDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductSkuSpec ddProductSkuSpec = new DdProductSkuSpec();
        BeanUtils.copyProperties(ddProductSkuSpecDto, ddProductSkuSpec);
        if (ddProductSkuSpecDto.getId() == null) {
            save(ddProductSkuSpec);
        } else {
            updateById(ddProductSkuSpec);
        }
        return ddProductSkuSpec.getId();
    }
}
