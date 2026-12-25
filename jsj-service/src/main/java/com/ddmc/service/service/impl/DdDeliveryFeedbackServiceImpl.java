package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdDeliveryFeedback;
import com.ddmc.service.mapper.DdDeliveryFeedbackMapper;
import com.ddmc.service.service.IDdDeliveryFeedbackService;
import com.ddmc.service.dto.DdDeliveryFeedbackDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 配送异常反馈表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdDeliveryFeedbackServiceImpl extends ServiceImpl<DdDeliveryFeedbackMapper, DdDeliveryFeedback> implements IDdDeliveryFeedbackService {

    @Override
    public Long addOrUpdate(DdDeliveryFeedbackDto ddDeliveryFeedbackDto) {
        if (ddDeliveryFeedbackDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdDeliveryFeedback ddDeliveryFeedback = new DdDeliveryFeedback();
        BeanUtils.copyProperties(ddDeliveryFeedbackDto, ddDeliveryFeedback);
        if (ddDeliveryFeedbackDto.getId() == null) {
            save(ddDeliveryFeedback);
        } else {
            updateById(ddDeliveryFeedback);
        }
        return ddDeliveryFeedback.getId();
    }
}
