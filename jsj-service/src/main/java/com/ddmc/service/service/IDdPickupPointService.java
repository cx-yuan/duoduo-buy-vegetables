package com.ddmc.service.service;


import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.dto.DdPickupPointDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 社区自提点表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdPickupPointService extends IService<DdPickupPoint> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdPickupPointDto ddPickupPointDto);
}
