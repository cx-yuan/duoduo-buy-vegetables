package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductStockLog;
import com.ddmc.service.mapper.DdProductStockLogMapper;
import com.ddmc.service.service.IDdProductStockLogService;
import com.ddmc.service.dto.DdProductStockLogDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 库存变动流水表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductStockLogServiceImpl extends ServiceImpl<DdProductStockLogMapper, DdProductStockLog> implements IDdProductStockLogService {

    @Override
    public Long addOrUpdate(DdProductStockLogDto ddProductStockLogDto) {
        if (ddProductStockLogDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductStockLog ddProductStockLog = new DdProductStockLog();
        BeanUtils.copyProperties(ddProductStockLogDto, ddProductStockLog);
        if (ddProductStockLogDto.getId() == null) {
            save(ddProductStockLog);
        } else {
            updateById(ddProductStockLog);
        }
        return ddProductStockLog.getId();
    }
}
