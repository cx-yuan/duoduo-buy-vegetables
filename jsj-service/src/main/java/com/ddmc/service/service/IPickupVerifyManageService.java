package com.ddmc.service.service;

import com.ddmc.service.dto.verify.AdminVerifyLogDetailVo;
import com.ddmc.service.dto.verify.AdminVerifyLogListVo;
import com.ddmc.service.dto.verify.AdminVerifyLogQuery;

import java.util.List;

/**
 * 后台提货核销记录查询服务（A13，只读）
 *
 * <p>仅开放列表及详情查询，不开放新增、编辑、删除、撤销核销或手动完成订单操作；
 * 核销记录与真实订单关联，订单后续进入售后退款流程时原核销记录仍保留。</p>
 */
public interface IPickupVerifyManageService {

    /**
     * 核销记录列表（订单编号/消费者/自提点/核销团长/核销时间范围筛选，提货码脱敏）
     */
    List<AdminVerifyLogListVo> selectVerifyLogList(AdminVerifyLogQuery query);

    /**
     * 核销记录详情（核销信息、核销团长信息、订单/消费者/商品/自提点快照及业务时间）
     */
    AdminVerifyLogDetailVo selectVerifyLogDetail(Long logId);
}
