package com.ddmc.service.dto.dashboard;

import com.ddmc.service.dto.pickup.PickupPointListVo;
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
 * 社区团长首页工作台数据（L01）
 *
 * <p>所有统计均限定当前登录团长所属自提点（按当前登录后台账号解析真实团长，不接收客户端团长ID）。</p>
 */
@Getter
@Setter
@NoArgsConstructor
public class LeaderDashboardVo implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 统计自然日 yyyy-MM-dd */
    private String statDate;
    /** 统计时区 */
    private String timezone;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long leaderId;
    private String leaderName;
    private String phone;
    /** 所属自提点列表（仅当前团长名下未删除自提点） */
    private List<PickupPointListVo> pickupPoints = new ArrayList<>();

    /** 待收货配送批次数量（批次状态=配送中，尚未确认收货） */
    private Long pendingReceiveBatchCount;
    /** 待自提订单数量（order_status=3 且 pay_status=1）= 可直接核销 + 退款处理中暂不可核销 */
    private Long pendingPickupOrderCount;
    /** 待自提且无进行中退款申请（可直接核销）的订单数量 */
    private Long pendingPickupAvailableCount;
    /** 待自提但存在进行中退款申请（暂不可核销）的订单数量 */
    private Long pendingPickupBlockedCount;
    /** 已完成订单数量（order_status=4） */
    private Long completedOrderCount;
    /** 今日实际核销数量（来源 dd_pickup_verify_log.verify_time） */
    private Long todayVerifiedCount;
    /** 今日核销统计日期 yyyy-MM-dd */
    private String todayVerifyDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private Date updateTime;
}
