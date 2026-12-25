package com.ddmc.service.service;


import com.ddmc.service.model.DdProductFavorite;
import com.ddmc.service.dto.DdProductFavoriteDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品收藏表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductFavoriteService extends IService<DdProductFavorite> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductFavoriteDto ddProductFavoriteDto);
}
