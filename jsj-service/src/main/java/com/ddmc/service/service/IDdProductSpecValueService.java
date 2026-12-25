package com.ddmc.service.service;


import com.ddmc.service.model.DdProductSpecValue;
import com.ddmc.service.dto.DdProductSpecValueDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品销售规格值表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductSpecValueService extends IService<DdProductSpecValue> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductSpecValueDto ddProductSpecValueDto);
}
