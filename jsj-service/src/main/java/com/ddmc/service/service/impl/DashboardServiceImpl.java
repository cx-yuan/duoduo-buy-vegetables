package com.ddmc.service.service.impl;

import com.ddmc.service.dto.dashboard.DailyAmountRow;
import com.ddmc.service.dto.dashboard.LeaderCountsRow;
import com.ddmc.service.dto.dashboard.LeaderDashboardVo;
import com.ddmc.service.dto.dashboard.PlatformCountsRow;
import com.ddmc.service.dto.dashboard.PlatformDashboardVo;
import com.ddmc.service.dto.dashboard.SalesTrendPointVo;
import com.ddmc.service.dto.pickup.PickupPointListVo;
import com.ddmc.service.mapper.DashboardMapper;
import com.ddmc.service.mapper.DdPickupPointMapper;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.service.IDashboardService;
import com.ddmc.service.service.ILeaderManageService;
import com.ddmc.service.support.OrderConstants;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页工作台统计服务实现（A18 / L01）
 *
 * <p>统计口径：</p>
 * <ul>
 *     <li>统一采用 Asia/Shanghai 时区自然日边界：[当日 00:00:00, 次日 00:00:00)</li>
 *     <li>支付金额按 dd_order.pay_time 与 paid_amount_cent 统计，包含之后退款的已支付订单</li>
 *     <li>退款金额按 dd_refund.status=3 且 refund_time 统计，退款计入实际退款发生日期</li>
 *     <li>净销售金额 = 对应期间支付金额 - 退款金额，允许为负</li>
 *     <li>订单数量按 create_time 统计创建订单数；支付订单数按 pay_time 统计</li>
 *     <li>SPU 数量仅统计未逻辑删除 SPU；库存预警/缺货与库存列表规则一致（未初始化库存不计入预警/缺货）</li>
 *     <li>所有统计仅通过数据库聚合查询完成，不加载订单明细到内存汇总；排除逻辑删除记录</li>
 *     <li>团长工作台严格按当前登录账号解析真实团长，并限定其名下自提点</li>
 * </ul>
 */
@Service
@Slf4j
public class DashboardServiceImpl implements IDashboardService {

    private static final int TREND_DAYS = 30;
    private static final int TREND_SHORT_DAYS = 7;
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    @Resource
    private DashboardMapper dashboardMapper;

    @Resource
    private ILeaderManageService leaderManageService;

    @Resource
    private DdPickupPointMapper ddPickupPointMapper;

    @Override
    public PlatformDashboardVo getPlatformDashboard() {
        LocalDate today = LocalDate.now(OrderConstants.CHINA_ZONE);
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();
        LocalDate trendStartDate = today.minusDays(TREND_DAYS - 1L);
        LocalDateTime trendStart = trendStartDate.atStartOfDay();

        List<DailyAmountRow> paidRows = dashboardMapper.selectPaidDaily(trendStart, tomorrowStart);
        List<DailyAmountRow> refundRows = dashboardMapper.selectRefundDaily(trendStart, tomorrowStart);
        Map<String, DailyAmountRow> paidMap = indexByDate(paidRows);
        Map<String, DailyAmountRow> refundMap = indexByDate(refundRows);

        List<SalesTrendPointVo> trend30d = new ArrayList<>(TREND_DAYS);
        long todayPaid = 0L;
        long todayRefund = 0L;
        long todayPaidOrders = 0L;
        for (int i = 0; i < TREND_DAYS; i++) {
            LocalDate date = trendStartDate.plusDays(i);
            String key = date.format(OrderConstants.DATE_FORMATTER);
            DailyAmountRow paidRow = paidMap.get(key);
            DailyAmountRow refundRow = refundMap.get(key);
            long paidAmount = paidRow == null ? 0L : nullToZero(paidRow.getAmountCent());
            long refundAmount = refundRow == null ? 0L : nullToZero(refundRow.getAmountCent());
            SalesTrendPointVo point = new SalesTrendPointVo();
            point.setDate(key);
            point.setPaidAmountCent(paidAmount);
            point.setRefundAmountCent(refundAmount);
            point.setNetSalesCent(paidAmount - refundAmount);
            trend30d.add(point);
            if (date.equals(today)) {
                todayPaid = paidAmount;
                todayRefund = refundAmount;
                todayPaidOrders = paidRow == null ? 0L : nullToZero(paidRow.getOrderCount());
            }
        }
        List<SalesTrendPointVo> trend7d = new ArrayList<>(
                trend30d.subList(TREND_DAYS - TREND_SHORT_DAYS, TREND_DAYS));

        long createdOrders = dashboardMapper.countCreatedOrders(todayStart, tomorrowStart);
        PlatformCountsRow counts = dashboardMapper.selectPlatformCounts();
        if (counts == null) {
            counts = new PlatformCountsRow();
        }

        PlatformDashboardVo vo = new PlatformDashboardVo();
        vo.setStatDate(today.format(OrderConstants.DATE_FORMATTER));
        vo.setStatStartTime(todayStart.format(DATE_TIME_FORMATTER));
        vo.setStatEndTime(tomorrowStart.format(DATE_TIME_FORMATTER));
        vo.setTimezone(OrderConstants.CHINA_ZONE.getId());
        vo.setPaidAmountCent(todayPaid);
        vo.setRefundAmountCent(todayRefund);
        vo.setNetSalesCent(todayPaid - todayRefund);
        vo.setOrderCount(createdOrders);
        vo.setPaidOrderCount(todayPaidOrders);
        vo.setSpuCount(nullToZero(counts.getSpuCount()));
        vo.setPendingDeliveryOrderCount(nullToZero(counts.getPendingDeliveryOrderCount()));
        vo.setStockWarningSkuCount(nullToZero(counts.getStockWarningSkuCount()));
        vo.setOutOfStockSkuCount(nullToZero(counts.getOutOfStockSkuCount()));
        vo.setPendingRefundCount(nullToZero(counts.getPendingRefundCount()));
        vo.setPendingLeaderApplicationCount(nullToZero(counts.getPendingLeaderApplicationCount()));
        vo.setTrend7d(trend7d);
        vo.setTrend30d(trend30d);
        vo.setUpdateTime(new Date());
        return vo;
    }

    @Override
    public LeaderDashboardVo getLeaderDashboard(Long sysUserId) {
        // 严格按当前登录后台账号解析真实团长（校验账号/团长启用状态与社区团长角色）
        DdLeader leader = leaderManageService.requireLeaderBySysUserId(sysUserId);
        LocalDate today = LocalDate.now(OrderConstants.CHINA_ZONE);
        LocalDateTime todayStart = today.atStartOfDay();
        LocalDateTime tomorrowStart = today.plusDays(1).atStartOfDay();

        LeaderDashboardVo vo = new LeaderDashboardVo();
        vo.setStatDate(today.format(OrderConstants.DATE_FORMATTER));
        vo.setTimezone(OrderConstants.CHINA_ZONE.getId());
        vo.setLeaderId(leader.getId());
        vo.setLeaderName(leader.getLeaderName());
        vo.setPhone(leader.getPhone());
        vo.setTodayVerifyDate(today.format(OrderConstants.DATE_FORMATTER));
        vo.setUpdateTime(new Date());

        List<PickupPointListVo> points = ddPickupPointMapper.selectLeaderPickupPoints(leader.getId());
        if (points == null) {
            points = new ArrayList<>();
        }
        vo.setPickupPoints(points);
        if (points.isEmpty()) {
            // 未关联自提点时返回空统计（不查询全平台数据）
            vo.setPendingReceiveBatchCount(0L);
            vo.setPendingPickupOrderCount(0L);
            vo.setPendingPickupAvailableCount(0L);
            vo.setPendingPickupBlockedCount(0L);
            vo.setCompletedOrderCount(0L);
            vo.setTodayVerifiedCount(0L);
            return vo;
        }

        LeaderCountsRow counts = dashboardMapper.selectLeaderCounts(leader.getId(), todayStart, tomorrowStart);
        if (counts == null) {
            counts = new LeaderCountsRow();
        }
        long available = nullToZero(counts.getPendingPickupAvailableCount());
        long blocked = nullToZero(counts.getPendingPickupBlockedCount());
        vo.setPendingReceiveBatchCount(nullToZero(counts.getPendingReceiveBatchCount()));
        vo.setPendingPickupAvailableCount(available);
        vo.setPendingPickupBlockedCount(blocked);
        vo.setPendingPickupOrderCount(available + blocked);
        vo.setCompletedOrderCount(nullToZero(counts.getCompletedOrderCount()));
        vo.setTodayVerifiedCount(nullToZero(counts.getTodayVerifiedCount()));
        return vo;
    }

    private Map<String, DailyAmountRow> indexByDate(List<DailyAmountRow> rows) {
        Map<String, DailyAmountRow> map = new HashMap<>();
        if (rows != null) {
            for (DailyAmountRow row : rows) {
                if (row != null && row.getStatDate() != null) {
                    map.put(row.getStatDate(), row);
                }
            }
        }
        return map;
    }

    private long nullToZero(Long value) {
        return value == null ? 0L : value;
    }
}
