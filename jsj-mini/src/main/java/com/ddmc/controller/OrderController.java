package com.ddmc.controller;

import com.ddmc.common.Result;
import com.ddmc.common.UserContext;
import com.ddmc.exception.ServiceException;
import com.ddmc.request.order.OrderCancelReq;
import com.ddmc.request.order.OrderCreateItemReq;
import com.ddmc.request.order.OrderCreateReq;
import com.ddmc.service.dto.order.OrderCancelCommand;
import com.ddmc.service.dto.order.OrderCreateCommand;
import com.ddmc.service.dto.order.OrderCreateItemCommand;
import com.ddmc.service.dto.order.OrderCreateResultVo;
import com.ddmc.service.dto.order.OrderDetailVo;
import com.ddmc.service.dto.order.OrderListQuery;
import com.ddmc.service.dto.order.OrderPageVo;
import com.ddmc.service.dto.order.OrderPreviewVo;
import com.ddmc.service.service.IOrderService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

/**
 * 消费者端订单（C08 订单结算 / C09 创建订单与模拟支付 / C10 我的订单）
 *
 * <p>默认鉴权拦截（需登录），消费者身份统一从服务端 UserContext 获取；
 * 金额、库存、商品状态、提货日期与自提点均由服务端重新校验，不接受客户端指定金额。</p>
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    @Resource
    private IOrderService orderService;

    /**
     * 订单确认预览（只读，不创建订单、不扣库存、不清空购物车）
     */
    @GetMapping("/preview")
    public Result<OrderPreviewVo> preview() {
        return Result.ok(orderService.previewOrder(requireUserId()));
    }

    /**
     * 创建订单（幂等；客户端请求标识结合数据库唯一约束）
     */
    @PostMapping
    public Result<OrderCreateResultVo> create(@RequestBody OrderCreateReq req) {
        Long userId = requireUserId();
        if (req == null) {
            throw new ServiceException("下单参数不能为空");
        }
        OrderCreateCommand command = new OrderCreateCommand();
        command.setClientRequestId(req.getClientRequestId());
        command.setPickupPointId(req.getPickupPointId());
        command.setExpectedPickupPointName(req.getExpectedPickupPointName());
        command.setExpectedPickupPointAddress(req.getExpectedPickupPointAddress());
        command.setExpectedPickupContactName(req.getExpectedPickupContactName());
        command.setExpectedPickupContactPhone(req.getExpectedPickupContactPhone());
        command.setExpectedPickupDate(req.getExpectedPickupDate());
        command.setExpectedTotalQuantity(req.getExpectedTotalQuantity());
        command.setExpectedTotalAmountCent(req.getExpectedTotalAmountCent());
        command.setRemark(req.getRemark());
        List<OrderCreateItemCommand> items = new ArrayList<>();
        if (req.getItems() != null) {
            for (OrderCreateItemReq itemReq : req.getItems()) {
                if (itemReq == null) {
                    continue;
                }
                OrderCreateItemCommand item = new OrderCreateItemCommand();
                item.setSkuId(itemReq.getSkuId());
                item.setQuantity(itemReq.getQuantity());
                item.setExpectedUnitPriceCent(itemReq.getExpectedUnitPriceCent());
                item.setExpectedAmountCent(itemReq.getExpectedAmountCent());
                items.add(item);
            }
        }
        command.setItems(items);
        return Result.ok(orderService.createOrder(userId, command));
    }

    /**
     * 我的订单分页列表（仅当前用户订单；status 为空返回全部，含已取消/已退款）
     */
    @GetMapping("/list")
    public Result<OrderPageVo> list(@RequestParam(value = "status", required = false) Integer status,
                                    @RequestParam(value = "pageNum", required = false) Integer pageNum,
                                    @RequestParam(value = "pageSize", required = false) Integer pageSize) {
        OrderListQuery query = new OrderListQuery();
        query.setStatus(status);
        query.setPageNum(pageNum);
        query.setPageSize(pageSize);
        return Result.ok(orderService.selectMyOrders(requireUserId(), query));
    }

    /**
     * 订单详情（校验归属，全部读取订单快照）
     */
    @GetMapping("/{orderId}")
    public Result<OrderDetailVo> detail(@PathVariable("orderId") Long orderId) {
        return Result.ok(orderService.selectOrderDetail(requireUserId(), orderId));
    }

    /**
     * 模拟支付（仅待支付未支付且未超过提货日期；支付金额读取订单金额）
     */
    @PostMapping("/{orderId}/pay")
    public Result<OrderDetailVo> pay(@PathVariable("orderId") Long orderId) {
        return Result.ok(orderService.payOrder(requireUserId(), orderId));
    }

    /**
     * 取消订单（仅待支付未支付；返还库存并记录取消原因）
     */
    @PostMapping("/{orderId}/cancel")
    public Result<OrderDetailVo> cancel(@PathVariable("orderId") Long orderId,
                                        @RequestBody(required = false) OrderCancelReq req) {
        OrderCancelCommand command = new OrderCancelCommand();
        if (req != null) {
            command.setReason(req.getReason());
        }
        return Result.ok(orderService.cancelOrder(requireUserId(), orderId, command));
    }

    private Long requireUserId() {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new ServiceException("未登录", 401);
        }
        return userId;
    }
}
