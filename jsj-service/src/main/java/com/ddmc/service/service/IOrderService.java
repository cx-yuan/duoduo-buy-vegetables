package com.ddmc.service.service;

import com.ddmc.service.dto.order.OrderCancelCommand;
import com.ddmc.service.dto.order.OrderCreateCommand;
import com.ddmc.service.dto.order.OrderCreateResultVo;
import com.ddmc.service.dto.order.OrderDetailVo;
import com.ddmc.service.dto.order.OrderListQuery;
import com.ddmc.service.dto.order.OrderPageVo;
import com.ddmc.service.dto.order.OrderPreviewVo;

/**
 * 消费者端订单服务（C08 订单结算 / C09 创建订单与模拟支付 / C10 我的订单）
 *
 * <p>核心业务规则：</p>
 * <ul>
 *     <li>结算仅针对当前用户勾选且有效的购物车记录，价格/库存/商品状态均由服务端重新查询计算</li>
 *     <li>提货日期按中国时区由服务端计算（今日下单、次日自提），不接受客户端指定</li>
 *     <li>创建订单、明细快照、库存扣减（类型4）、库存流水、删除已结算购物车记录在同一事务完成</li>
 *     <li>创建订单通过用户+客户端请求标识唯一约束与请求摘要实现真正幂等</li>
 *     <li>支付仅支持模拟支付，支付与取消通过订单行锁+条件更新互斥</li>
 *     <li>取消仅允许待支付未支付订单，库存返还使用类型5，重复取消不重复返还</li>
 * </ul>
 */
public interface IOrderService {

    /**
     * 订单确认预览（只读，不创建订单、不扣减库存、不清空购物车）
     */
    OrderPreviewVo previewOrder(Long userId);

    /**
     * 创建订单（幂等；返回原订单或新建订单结果）
     */
    OrderCreateResultVo createOrder(Long userId, OrderCreateCommand command);

    /**
     * 我的订单分页列表（仅当前用户订单；status 为空返回全部含已取消/已退款）
     */
    OrderPageVo selectMyOrders(Long userId, OrderListQuery query);

    /**
     * 订单详情（校验归属，全部读取订单快照）
     */
    OrderDetailVo selectOrderDetail(Long userId, Long orderId);

    /**
     * 模拟支付（仅待支付未支付且未超过提货日期；重复支付幂等返回已支付订单）
     */
    OrderDetailVo payOrder(Long userId, Long orderId);

    /**
     * 取消订单（仅待支付未支付；返还库存并记录类型5流水；重复取消幂等不重复返还）
     */
    OrderDetailVo cancelOrder(Long userId, Long orderId, OrderCancelCommand command);
}
