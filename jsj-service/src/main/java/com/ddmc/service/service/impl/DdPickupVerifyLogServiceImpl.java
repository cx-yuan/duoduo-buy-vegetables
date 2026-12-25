package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdPickupVerifyLog;
import com.ddmc.service.mapper.DdPickupVerifyLogMapper;
import com.ddmc.service.service.IDdPickupVerifyLogService;
import com.ddmc.service.dto.DdPickupVerifyLogDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 提货核销记录表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdPickupVerifyLogServiceImpl extends ServiceImpl<DdPickupVerifyLogMapper, DdPickupVerifyLog> implements IDdPickupVerifyLogService {

    @Override
    public Long addOrUpdate(DdPickupVerifyLogDto ddPickupVerifyLogDto) {
        if (ddPickupVerifyLogDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdPickupVerifyLog ddPickupVerifyLog = new DdPickupVerifyLog();
        BeanUtils.copyProperties(ddPickupVerifyLogDto, ddPickupVerifyLog);
        if (ddPickupVerifyLogDto.getId() == null) {
            save(ddPickupVerifyLog);
        } else {
            updateById(ddPickupVerifyLog);
        }
        return ddPickupVerifyLog.getId();
    }
}
