package com.ddmc.service.service;


import com.ddmc.service.model.DdLeaderApplication;
import com.ddmc.service.dto.DdLeaderApplicationDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 团长入驻申请表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdLeaderApplicationService extends IService<DdLeaderApplication> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdLeaderApplicationDto ddLeaderApplicationDto);
}
