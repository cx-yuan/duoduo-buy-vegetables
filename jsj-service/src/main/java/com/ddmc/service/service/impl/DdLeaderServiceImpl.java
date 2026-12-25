package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdLeader;
import com.ddmc.service.mapper.DdLeaderMapper;
import com.ddmc.service.service.IDdLeaderService;
import com.ddmc.service.dto.DdLeaderDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 社区团长表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdLeaderServiceImpl extends ServiceImpl<DdLeaderMapper, DdLeader> implements IDdLeaderService {

    @Override
    public Long addOrUpdate(DdLeaderDto ddLeaderDto) {
        if (ddLeaderDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdLeader ddLeader = new DdLeader();
        BeanUtils.copyProperties(ddLeaderDto, ddLeader);
        if (ddLeaderDto.getId() == null) {
            save(ddLeader);
        } else {
            updateById(ddLeader);
        }
        return ddLeader.getId();
    }
}
