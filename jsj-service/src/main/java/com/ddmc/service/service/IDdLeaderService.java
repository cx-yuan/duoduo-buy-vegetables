package com.ddmc.service.service;


import com.ddmc.service.model.DdLeader;
import com.ddmc.service.dto.DdLeaderDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 社区团长表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdLeaderService extends IService<DdLeader> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdLeaderDto ddLeaderDto);
}
