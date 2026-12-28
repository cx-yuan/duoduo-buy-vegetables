package com.ddmc.service.mapper;

import com.ddmc.service.dto.dashboard.DailyAmountRow;
import com.ddmc.service.dto.dashboard.LeaderCountsRow;
import com.ddmc.service.dto.dashboard.PlatformCountsRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 首页工作台统计 Mapper（A18 / L01，只读聚合统计，不修改任何业务数据）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DashboardMapper.xml</p>
 */
@Mapper
public interface DashboardMapper {

    /**
     * 按支付时间（pay_time）自然日聚合实际支付金额与支付订单数（包含之后退款的已支付订单）
     */
    List<DailyAmountRow> selectPaidDaily(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 按退款时间（refund_time）自然日聚合已退款金额（status=3 已退款）
     */
    List<DailyAmountRow> selectRefundDaily(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 统计指定时间范围内创建的订单数（按 create_time）
     */
    long countCreatedOrders(@Param("start") LocalDateTime start, @Param("end") LocalDateTime end);

    /**
     * 平台工作台汇总计数（SPU、待配送订单、库存预警/缺货 SKU、待审核退款、待审核团长入驻）
     */
    PlatformCountsRow selectPlatformCounts();

    /**
     * 团长工作台汇总计数（仅统计当前团长所属自提点）
     */
    LeaderCountsRow selectLeaderCounts(@Param("leaderId") Long leaderId,
                                       @Param("start") LocalDateTime start,
                                       @Param("end") LocalDateTime end);
}
