package com.ddmc.service.service;


import com.ddmc.service.model.DdDeliveryFeedback;
import com.ddmc.service.dto.DdDeliveryFeedbackDto;
import com.baomidou.mybatisplus.extension.service.IService;


/**
 * 配送异常反馈表 Service（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
public interface IDdDeliveryFeedbackService extends IService<DdDeliveryFeedback> {

    /**
     * 新增或更新，返回主键 ID
     */
    Long addOrUpdate(DdDeliveryFeedbackDto ddDeliveryFeedbackDto);
}
