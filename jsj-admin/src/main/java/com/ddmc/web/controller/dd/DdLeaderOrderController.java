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
import com.ddmc.service.dto.delivery.LeaderOrderDetailVo;
import com.ddmc.service.dto.delivery.LeaderOrderListQuery;
import com.ddmc.service.dto.delivery.LeaderOrderListVo;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderDeliveryService;
import com.ddmc.service.service.ILeaderManageService;

/**
 * 团长端自提订单管理（社区团长，L04）
 *
 * <p>仅提供所属自提点待自提/已完成订单的查询与详情（只读），
 * 不开放修改订单状态、取消订单、退款或直接完成订单接口；
 * 团长身份由当前登录后台账号解析，禁止跨自提点访问。</p>
 */
@RestController
@RequestMapping("/dd/leaderOrder")
public class DdLeaderOrderController extends BaseController
{
    @Resource
    private ILeaderManageService leaderManageService;

    @Resource
    private ILeaderDeliveryService leaderDeliveryService;

    /**
     * 分页查询本人所属自提点的自提订单列表（默认待自提优先）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderOrder:list')")
    @GetMapping("/list")
    public TableDataInfo list(LeaderOrderListQuery query)
    {
        // 先解析当前登录团长，再 startPage，确保分页作用于列表查询SQL
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(getUserId());
        startPage();
        List<LeaderOrderListVo> list = leaderDeliveryService.selectLeaderOrders(leader.getId(), query);
        return getDataTable(list);
    }

    /**
     * 查询本人所属自提点的订单详情（订单快照、商品快照、金额及业务时间，消费者手机号脱敏）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderOrder:query')")
    @GetMapping("/{orderId}")
    public AjaxResult getInfo(@PathVariable("orderId") Long orderId)
    {
        LeaderOrderDetailVo detail = leaderDeliveryService.selectLeaderOrderDetail(getUserId(), orderId);
        return success(detail);
    }
}
