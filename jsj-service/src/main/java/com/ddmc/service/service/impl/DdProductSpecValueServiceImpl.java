package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductSpecValue;
import com.ddmc.service.mapper.DdProductSpecValueMapper;
import com.ddmc.service.service.IDdProductSpecValueService;
import com.ddmc.service.dto.DdProductSpecValueDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品销售规格值表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductSpecValueServiceImpl extends ServiceImpl<DdProductSpecValueMapper, DdProductSpecValue> implements IDdProductSpecValueService {

    @Override
    public Long addOrUpdate(DdProductSpecValueDto ddProductSpecValueDto) {
        if (ddProductSpecValueDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductSpecValue ddProductSpecValue = new DdProductSpecValue();
        BeanUtils.copyProperties(ddProductSpecValueDto, ddProductSpecValue);
        if (ddProductSpecValueDto.getId() == null) {
            save(ddProductSpecValue);
        } else {
            updateById(ddProductSpecValue);
        }
        return ddProductSpecValue.getId();
    }
}
