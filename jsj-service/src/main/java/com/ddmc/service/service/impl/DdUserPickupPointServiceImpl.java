package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdUserPickupPoint;
import com.ddmc.service.mapper.DdUserPickupPointMapper;
import com.ddmc.service.service.IDdUserPickupPointService;
import com.ddmc.service.dto.DdUserPickupPointDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 用户常用自提点表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdUserPickupPointServiceImpl extends ServiceImpl<DdUserPickupPointMapper, DdUserPickupPoint> implements IDdUserPickupPointService {

    @Override
    public Long addOrUpdate(DdUserPickupPointDto ddUserPickupPointDto) {
        if (ddUserPickupPointDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdUserPickupPoint ddUserPickupPoint = new DdUserPickupPoint();
        BeanUtils.copyProperties(ddUserPickupPointDto, ddUserPickupPoint);
        if (ddUserPickupPointDto.getId() == null) {
            save(ddUserPickupPoint);
        } else {
            updateById(ddUserPickupPoint);
        }
        return ddUserPickupPoint.getId();
    }
}
