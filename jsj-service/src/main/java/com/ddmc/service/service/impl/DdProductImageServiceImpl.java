package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductImage;
import com.ddmc.service.mapper.DdProductImageMapper;
import com.ddmc.service.service.IDdProductImageService;
import com.ddmc.service.dto.DdProductImageDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品图片表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductImageServiceImpl extends ServiceImpl<DdProductImageMapper, DdProductImage> implements IDdProductImageService {

    @Override
    public Long addOrUpdate(DdProductImageDto ddProductImageDto) {
        if (ddProductImageDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductImage ddProductImage = new DdProductImage();
        BeanUtils.copyProperties(ddProductImageDto, ddProductImage);
        if (ddProductImageDto.getId() == null) {
            save(ddProductImage);
        } else {
            updateById(ddProductImage);
        }
        return ddProductImage.getId();
    }
}
