package com.ddmc.service.service;


import com.ddmc.service.model.DdRefund;
import com.ddmc.service.dto.DdRefundDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 售后退款申请表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdRefundService extends IService<DdRefund> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdRefundDto ddRefundDto);
}
