package com.ddmc.service.service;

import com.ddmc.service.dto.order.AdminOrderDetailVo;
import com.ddmc.service.dto.order.AdminOrderListQuery;
import com.ddmc.service.dto.order.AdminOrderListVo;

import java.util.List;

/**
 * 后台订单管理服务（A10，只读查询，不开放新增/修改/删除/改状态/强制支付）
 */
public interface IOrderManageService {

    /**
     * 后台订单列表查询（订单编号/消费者/自提点/订单状态/支付状态/下单时间范围/提货日期）
     */
    List<AdminOrderListVo> selectOrderList(AdminOrderListQuery query);

    /**
     * 后台订单详情（订单快照 + 消费者信息，手机号脱敏）
     */
    AdminOrderDetailVo selectOrderDetail(Long orderId);
}
