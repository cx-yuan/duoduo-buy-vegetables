package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdLeaderApplication;
import com.ddmc.service.mapper.DdLeaderApplicationMapper;
import com.ddmc.service.service.IDdLeaderApplicationService;
import com.ddmc.service.dto.DdLeaderApplicationDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 团长入驻申请表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdLeaderApplicationServiceImpl extends ServiceImpl<DdLeaderApplicationMapper, DdLeaderApplication> implements IDdLeaderApplicationService {

    @Override
    public Long addOrUpdate(DdLeaderApplicationDto ddLeaderApplicationDto) {
        if (ddLeaderApplicationDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdLeaderApplication ddLeaderApplication = new DdLeaderApplication();
        BeanUtils.copyProperties(ddLeaderApplicationDto, ddLeaderApplication);
        if (ddLeaderApplicationDto.getId() == null) {
            save(ddLeaderApplication);
        } else {
            updateById(ddLeaderApplication);
        }
        return ddLeaderApplication.getId();
    }
}
