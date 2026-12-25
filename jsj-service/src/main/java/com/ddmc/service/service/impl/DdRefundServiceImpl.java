package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdRefund;
import com.ddmc.service.mapper.DdRefundMapper;
import com.ddmc.service.service.IDdRefundService;
import com.ddmc.service.dto.DdRefundDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 售后退款申请表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdRefundServiceImpl extends ServiceImpl<DdRefundMapper, DdRefund> implements IDdRefundService {

    @Override
    public Long addOrUpdate(DdRefundDto ddRefundDto) {
        if (ddRefundDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdRefund ddRefund = new DdRefund();
        BeanUtils.copyProperties(ddRefundDto, ddRefund);
        if (ddRefundDto.getId() == null) {
            save(ddRefund);
        } else {
            updateById(ddRefund);
        }
        return ddRefund.getId();
    }
}
