package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.service.IDdPickupPointService;
import com.ddmc.service.dto.DdPickupPointDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 社区自提点表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdPickupPointServiceImpl extends ServiceImpl<DdPickupPointMapper, DdPickupPoint> implements IDdPickupPointService {

    @Override
    public Long addOrUpdate(DdPickupPointDto ddPickupPointDto) {
        if (ddPickupPointDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdPickupPoint ddPickupPoint = new DdPickupPoint();
        BeanUtils.copyProperties(ddPickupPointDto, ddPickupPoint);
        if (ddPickupPointDto.getId() == null) {
            save(ddPickupPoint);
        } else {
            updateById(ddPickupPoint);
        }
        return ddPickupPoint.getId();
    }
}
