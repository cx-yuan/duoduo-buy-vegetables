package com.ddmc.service.service;


import com.ddmc.service.model.DdProductSpec;
import com.ddmc.service.dto.DdProductSpecDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 商品销售规格表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdProductSpecService extends IService<DdProductSpec> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdProductSpecDto ddProductSpecDto);
}
