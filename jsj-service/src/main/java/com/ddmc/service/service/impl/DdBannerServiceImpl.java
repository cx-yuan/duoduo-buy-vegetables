package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdBanner;
import com.ddmc.service.mapper.DdBannerMapper;
import com.ddmc.service.service.IDdBannerService;
import com.ddmc.service.dto.DdBannerDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商城轮播图表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdBannerServiceImpl extends ServiceImpl<DdBannerMapper, DdBanner> implements IDdBannerService {

    @Override
    public Long addOrUpdate(DdBannerDto ddBannerDto) {
        if (ddBannerDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdBanner ddBanner = new DdBanner();
        BeanUtils.copyProperties(ddBannerDto, ddBanner);
        if (ddBannerDto.getId() == null) {
            save(ddBanner);
        } else {
            updateById(ddBanner);
        }
        return ddBanner.getId();
    }
}
