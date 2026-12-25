package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductSpec;
import com.ddmc.service.mapper.DdProductSpecMapper;
import com.ddmc.service.service.IDdProductSpecService;
import com.ddmc.service.dto.DdProductSpecDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品销售规格表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductSpecServiceImpl extends ServiceImpl<DdProductSpecMapper, DdProductSpec> implements IDdProductSpecService {

    @Override
    public Long addOrUpdate(DdProductSpecDto ddProductSpecDto) {
        if (ddProductSpecDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductSpec ddProductSpec = new DdProductSpec();
        BeanUtils.copyProperties(ddProductSpecDto, ddProductSpec);
        if (ddProductSpecDto.getId() == null) {
            save(ddProductSpec);
        } else {
            updateById(ddProductSpec);
        }
        return ddProductSpec.getId();
    }
}
