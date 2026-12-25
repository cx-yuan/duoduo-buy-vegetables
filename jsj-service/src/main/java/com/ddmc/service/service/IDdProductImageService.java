package com.ddmc.service.service;


import com.ddmc.service.model.DdProductImage;
import com.ddmc.service.dto.DdProductImageDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品图片表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductImageService extends IService<DdProductImage> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductImageDto ddProductImageDto);
}
