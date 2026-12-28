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
import com.ddmc.service.dto.refund.LeaderRefundDetailVo;
import com.ddmc.service.dto.refund.LeaderRefundListVo;
import com.ddmc.service.dto.refund.LeaderRefundQuery;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.service.ILeaderRefundService;

/**
 * 团长端售后记录（社区团长，L07，只读）
 *
 * <p>团长身份由当前登录后台账号解析真实团长，仅能查看本人所属自提点关联的退款申请；
 * 仅具备查询权限，不允许审核、执行退款、修改退款金额或查看其他自提点售后记录。</p>
 */
@RestController
@RequestMapping("/dd/leaderRefund")
public class DdLeaderRefundController extends BaseController
{
    @Resource
    private ILeaderManageService leaderManageService;

    @Resource
    private ILeaderRefundService leaderRefundService;

    /**
     * 分页查询本人所属自提点的售后记录（退款单号/订单编号/自提点/退款状态/申请时间筛选）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderRefund:list')")
    @GetMapping("/list")
    public TableDataInfo list(LeaderRefundQuery query)
    {
        // 先解析当前登录团长，再 startPage，确保分页作用于列表查询SQL
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(getUserId());
        startPage();
        List<LeaderRefundListVo> list = leaderRefundService.selectRefundList(leader.getId(), query);
        return getDataTable(list);
    }

    /**
     * 查询本人所属自提点的售后记录详情（消费者信息脱敏，只读）
     */
    @PreAuthorize("@ss.hasPermi('dd:leaderRefund:list')")
    @GetMapping("/{refundId}")
    public AjaxResult getInfo(@PathVariable("refundId") Long refundId)
    {
        LeaderRefundDetailVo detail = leaderRefundService.selectRefundDetail(getUserId(), refundId);
        return success(detail);
    }
}
