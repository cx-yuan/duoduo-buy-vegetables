package com.ddmc.service.service;

import com.ddmc.service.dto.refund.LeaderRefundDetailVo;
import com.ddmc.service.dto.refund.LeaderRefundListVo;
import com.ddmc.service.dto.refund.LeaderRefundQuery;

import java.util.List;

/**
 * 团长端售后记录查询服务（L07，只读，仅本人所属自提点）
 *
 * <p>团长仅具备查询权限，不允许审核、执行退款、修改退款金额或查看其他自提点售后记录。</p>
 */
public interface ILeaderRefundService {

    /**
     * 团长端售后记录列表（仅本人所属自提点；leaderId 由管理端在 startPage 之前解析）
     */
    List<LeaderRefundListVo> selectRefundList(Long leaderId, LeaderRefundQuery query);

    /**
     * 团长端售后记录详情（校验所属自提点归属，消费者信息脱敏）
     */
    LeaderRefundDetailVo selectRefundDetail(Long sysUserId, Long refundId);
}
