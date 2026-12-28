package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.delivery.DeliveryBatchCreateCommand;
import com.ddmc.service.dto.delivery.DeliveryBatchDetailVo;
import com.ddmc.service.dto.delivery.DeliveryBatchListVo;
import com.ddmc.service.dto.delivery.DeliveryBatchQuery;
import com.ddmc.service.dto.delivery.DeliveryPendingGroupDetailVo;
import com.ddmc.service.dto.delivery.DeliveryPendingGroupVo;
import com.ddmc.service.dto.delivery.DeliveryPendingQuery;
import com.ddmc.service.service.IDeliveryManageService;

/**
 * 后台配送管理（平台管理员，A11）
 *
 * <p>权限分离：待配送汇总/批次列表 dd:delivery:list、分组与批次详情 dd:delivery:query、
 * 创建批次 dd:delivery:create、确认发货 dd:delivery:dispatch；
 * 仅平台管理员角色授予，社区团长无后台配送管理权限。</p>
 */
@RestController
@RequestMapping("/dd/delivery")
public class DdDeliveryController extends BaseController
{
    @Resource
    private IDeliveryManageService deliveryManageService;

    /**
     * 分页查询待配送订单汇总（按自提点+提货日期分组，含SKU商品配送明细）
     */
    @PreAuthorize("@ss.hasPermi('dd:delivery:list')")
    @GetMapping("/pendingGroups")
    public TableDataInfo pendingGroups(DeliveryPendingQuery query)
    {
        startPage();
        List<DeliveryPendingGroupVo> list = deliveryManageService.selectPendingGroups(query);
        return getDataTable(list);
    }

    /**
     * 查询待配送分组详情（SKU汇总 + 具体订单清单）
     */
    @PreAuthorize("@ss.hasPermi('dd:delivery:query')")
    @GetMapping("/pendingGroup/detail")
    public AjaxResult pendingGroupDetail(@RequestParam("pickupPointId") Long pickupPointId,
                                         @RequestParam("pickupDate") String pickupDate)
    {
        DeliveryPendingGroupDetailVo detail = deliveryManageService.selectPendingGroupDetail(pickupPointId, pickupDate);
        return success(detail);
    }

    /**
     * 创建配送批次（同一自提点、同一提货日期；批次与订单关联同事务）
     */
    @PreAuthorize("@ss.hasPermi('dd:delivery:create')")
    @Log(title = "配送批次管理", businessType = BusinessType.INSERT)
    @PostMapping("/batch")
    public AjaxResult createBatch(@RequestBody DeliveryBatchCreateCommand command)
    {
        if (command == null)
        {
            return error("创建批次参数不能为空");
        }
        // 操作人取当前登录后台账号ID，不接收前端传值
        command.setOperatorId(getUserId());
        Long batchId = deliveryManageService.createBatch(command);
        return success(batchId);
    }

    /**
     * 分页查询配送批次列表（编号/自提点/提货日期/配送状态筛选）
     */
    @PreAuthorize("@ss.hasPermi('dd:delivery:list')")
    @GetMapping("/batch/list")
    public TableDataInfo batchList(DeliveryBatchQuery query)
    {
        startPage();
        List<DeliveryBatchListVo> list = deliveryManageService.selectBatchList(query);
        return getDataTable(list);
    }

    /**
     * 查询配送批次详情（批次信息、自提点及负责人、商品汇总、关联订单、进度时间）
     */
    @PreAuthorize("@ss.hasPermi('dd:delivery:query')")
    @GetMapping("/batch/{batchId}")
    public AjaxResult batchDetail(@PathVariable("batchId") Long batchId)
    {
        DeliveryBatchDetailVo detail = deliveryManageService.selectBatchDetail(batchId);
        return success(detail);
    }

    /**
     * 确认发货（批次 0->1，关联订单 1->2，同一事务；重复发货幂等）
     */
    @PreAuthorize("@ss.hasPermi('dd:delivery:dispatch')")
    @Log(title = "配送批次发货", businessType = BusinessType.UPDATE)
    @PostMapping("/batch/{batchId}/dispatch")
    public AjaxResult dispatchBatch(@PathVariable("batchId") Long batchId)
    {
        return toAjax(deliveryManageService.dispatchBatch(batchId, getUserId()));
    }
}
