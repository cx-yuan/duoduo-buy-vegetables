package com.ddmc.service.dto.dashboard;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 平台管理员首页工作台数据（A18）
 *
 * <p>统计口径：Asia/Shanghai 自然日 [00:00:00, 次日 00:00:00)；金额单位为分。</p>
 */
@Getter
@Setter
@NoArgsConstructor
public class PlatformDashboardVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 统计自然日 yyyy-MM-dd */
    private String statDate;
    /** 统计开始时间 yyyy-MM-dd HH:mm:ss（含） */
    private String statStartTime;
    /** 统计结束时间 yyyy-MM-dd HH:mm:ss（不含） */
    private String statEndTime;
    /** 统计时区 */
    private String timezone;

    /** 今日实际支付金额（分）：按 pay_time 统计，包含之后退款的已支付订单 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long paidAmountCent;
    /** 今日实际退款金额（分）：按 refund_time 统计已退款记录 */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long refundAmountCent;
    /** 今日净销售金额（分）= 支付金额 - 退款金额（允许为负） */
    @JsonSerialize(using = ToStringSerializer.class)
    private Long netSalesCent;

    /** 今日创建订单数（按 create_time 统计） */
    private Long orderCount;
    /** 今日支付订单数（按 pay_time 统计） */
    private Long paidOrderCount;

    /** 未逻辑删除的 SPU 数量 */
    private Long spuCount;
    /** 待配送订单数（order_status=1 且 pay_status=1） */
    private Long pendingDeliveryOrderCount;
    /** 库存预警 SKU 数（已初始化库存且 0 < 库存 <= 预警值） */
    private Long stockWarningSkuCount;
    /** 缺货 SKU 数（已初始化库存且库存 <= 0） */
    private Long outOfStockSkuCount;
    /** 待审核退款申请数（dd_refund.status=0） */
    private Long pendingRefundCount;
    /** 待审核团长入驻申请数（dd_leader_application.audit_status=0） */
    private Long pendingLeaderApplicationCount;

    /** 最近7天销售趋势（连续自然日，缺失日期补零） */
    private List<SalesTrendPointVo> trend7d = new ArrayList<>();
    /** 最近30天销售趋势（连续自然日，缺失日期补零） */
    private List<SalesTrendPointVo> trend30d = new ArrayList<>();

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
