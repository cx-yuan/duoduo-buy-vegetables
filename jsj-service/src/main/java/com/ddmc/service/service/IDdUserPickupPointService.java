package com.ddmc.service.service;


import com.ddmc.service.model.DdUserPickupPoint;
import com.ddmc.service.dto.DdUserPickupPointDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 用户常用自提点表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdUserPickupPointService extends IService<DdUserPickupPoint> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdUserPickupPointDto ddUserPickupPointDto);
}
