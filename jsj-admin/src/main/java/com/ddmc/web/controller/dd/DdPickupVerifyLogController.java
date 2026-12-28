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
import com.ddmc.service.dto.verify.AdminVerifyLogDetailVo;
import com.ddmc.service.dto.verify.AdminVerifyLogListVo;
import com.ddmc.service.dto.verify.AdminVerifyLogQuery;
import com.ddmc.service.service.IPickupVerifyManageService;

/**
 * 后台提货核销记录（平台管理员，A13）
 *
 * <p>仅开放列表及详情查询（只读），不开放新增、编辑、删除、撤销核销或手动完成订单操作；
 * 核销记录与真实订单关联，订单后续进入售后退款流程时原核销记录仍保留。</p>
 */
@RestController
@RequestMapping("/dd/pickupVerifyLog")
public class DdPickupVerifyLogController extends BaseController
{
    @Resource
    private IPickupVerifyManageService pickupVerifyManageService;

    /**
     * 分页查询核销记录列表（订单编号/消费者/自提点/核销团长/核销时间范围，提货码脱敏）
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupVerifyLog:list')")
    @GetMapping("/list")
    public TableDataInfo list(AdminVerifyLogQuery query)
    {
        startPage();
        List<AdminVerifyLogListVo> list = pickupVerifyManageService.selectVerifyLogList(query);
        return getDataTable(list);
    }

    /**
     * 查询核销记录详情（核销信息、核销团长信息、订单/消费者/商品/自提点快照及业务时间）
     */
    @PreAuthorize("@ss.hasPermi('dd:pickupVerifyLog:query')")
    @GetMapping("/{logId}")
    public AjaxResult getInfo(@PathVariable("logId") Long logId)
    {
        AdminVerifyLogDetailVo detail = pickupVerifyManageService.selectVerifyLogDetail(logId);
        return success(detail);
    }
}
