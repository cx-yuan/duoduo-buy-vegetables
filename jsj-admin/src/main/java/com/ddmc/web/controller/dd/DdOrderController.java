package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.service.dto.order.AdminOrderDetailVo;
import com.ddmc.service.dto.order.AdminOrderListQuery;
import com.ddmc.service.dto.order.AdminOrderListVo;
import com.ddmc.service.service.IOrderManageService;

/**
 * 后台订单管理（平台管理员，A10）
 *
 * <p>仅提供订单查询与详情查看（只读），不开放新增、修改、删除、修改状态或强制支付接口；
 * 业务查询与快照读取统一由 jsj-service 的 IOrderManageService 完成。</p>
 */
@RestController
@RequestMapping("/dd/order")
public class DdOrderController extends BaseController
{
    @Resource
    private IOrderManageService orderManageService;

    /**
     * 分页查询订单列表（订单编号/消费者/自提点/订单状态/支付状态/下单时间范围/提货日期）
     */
    @PreAuthorize("@ss.hasPermi('dd:order:list')")
    @GetMapping("/list")
    public TableDataInfo list(AdminOrderListQuery query)
    {
        startPage();
        List<AdminOrderListVo> list = orderManageService.selectOrderList(query);
        return getDataTable(list);
    }

    /**
     * 查询订单详情（订单快照 + 消费者信息）
     */
    @PreAuthorize("@ss.hasPermi('dd:order:query')")
    @GetMapping("/{orderId}")
    public AjaxResult getInfo(@PathVariable("orderId") Long orderId)
    {
        AdminOrderDetailVo detail = orderManageService.selectOrderDetail(orderId);
        return success(detail);
    }
}
