package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.delivery.DeliveryBatchDetailVo;
import com.ddmc.service.dto.delivery.DeliveryBatchListVo;
import com.ddmc.service.dto.delivery.LeaderDeliveryBatchQuery;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderDeliveryService;
import com.ddmc.service.service.ILeaderManageService;

/**
 * 团长端配送收货（社区团长，L03）
 *
 * <p>按当前登录后台账号（sys_user.user_id）解析真实团长并校验所属自提点，
 * 不信任客户端传入的团长ID；仅允许查看及确认收货本人所属自提点的配送批次。</p>
 */
@RestController
@RequestMapping("/dd/leaderDelivery")
public class DdLeaderDeliveryController extends BaseController
{
    @Resource
    private ILeaderManageService leaderManageService;

    @Resource
    private ILeaderDeliveryService leaderDeliveryService;

    /**
     * 分页查询本人所属自提点的配送批次列表（自提点/提货日期/配送状态筛选）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderDelivery:list')")
    @GetMapping("/batch/list")
    public TableDataInfo batchList(LeaderDeliveryBatchQuery query)
    {
        // 先解析当前登录团长，再 startPage，确保分页作用于列表查询SQL
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(getUserId());
        startPage();
        List<DeliveryBatchListVo> list = leaderDeliveryService.selectLeaderBatchList(leader.getId(), query);
        return getDataTable(list);
    }

    /**
     * 查询本人所属自提点的配送批次详情（商品汇总清单、关联订单、配送及收货时间）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderDelivery:query')")
    @GetMapping("/batch/{batchId}")
    public AjaxResult batchDetail(@PathVariable("batchId") Long batchId)
    {
        DeliveryBatchDetailVo detail = leaderDeliveryService.selectLeaderBatchDetail(getUserId(), batchId);
        return success(detail);
    }

    /**
     * 确认收货（批次 1->2，关联订单 2->3，生成提货码，保存收货团长；重复确认幂等）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderDelivery:receive')")
    @Log(title = "团长配送收货", businessType = BusinessType.UPDATE)
    @PostMapping("/batch/{batchId}/receive")
    public AjaxResult receiveBatch(@PathVariable("batchId") Long batchId)
    {
        return toAjax(leaderDeliveryService.receiveBatch(getUserId(), batchId));
    }
}
