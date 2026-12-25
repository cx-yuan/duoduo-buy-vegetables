package com.ddmc.service.service;


import com.ddmc.service.model.DdBanner;
import com.ddmc.service.dto.DdBannerDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商城轮播图表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdBannerService extends IService<DdBanner> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdBannerDto ddBannerDto);
}
