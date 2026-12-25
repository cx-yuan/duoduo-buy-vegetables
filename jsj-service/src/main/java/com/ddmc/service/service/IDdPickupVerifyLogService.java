package com.ddmc.service.service;


import com.ddmc.service.model.DdPickupVerifyLog;
import com.ddmc.service.dto.DdPickupVerifyLogDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 提货核销记录表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdPickupVerifyLogService extends IService<DdPickupVerifyLog> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdPickupVerifyLogDto ddPickupVerifyLogDto);
}
