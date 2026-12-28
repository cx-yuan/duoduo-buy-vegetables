package com.ddmc.service.service;

import com.ddmc.service.dto.delivery.DeliveryBatchDetailVo;
import com.ddmc.service.dto.delivery.DeliveryBatchListVo;
import com.ddmc.service.dto.delivery.LeaderDeliveryBatchQuery;
import com.ddmc.service.dto.delivery.LeaderOrderDetailVo;
import com.ddmc.service.dto.delivery.LeaderOrderListQuery;
import com.ddmc.service.dto.delivery.LeaderOrderListVo;

import java.util.List;

/**
 * 团长端配送与自提订单服务（L03 配送收货、L04 自提订单管理）
 *
 * <p>所有数据均按当前登录后台账号解析的真实团长（dd_leader）所属自提点隔离，
 * 不信任前端传入的团长ID，禁止跨自提点查看或操作。</p>
 */
public interface ILeaderDeliveryService {

    /**
     * 团长端配送批次列表（仅本人所属自提点；leaderId 由管理端在 startPage 之前解析）
     */
    List<DeliveryBatchListVo> selectLeaderBatchList(Long leaderId, LeaderDeliveryBatchQuery query);

    /**
     * 团长端配送批次详情（仅本人所属自提点，校验批次归属）
     */
    DeliveryBatchDetailVo selectLeaderBatchDetail(Long sysUserId, Long batchId);

    /**
     * 团长确认收货（批次 1->2，关联订单 2->3，生成提货码，保存收货团长，同一事务；重复确认幂等）
     */
    boolean receiveBatch(Long sysUserId, Long batchId);

    /**
     * 团长端自提订单列表（仅所属自提点的待自提/已完成订单；leaderId 由管理端在 startPage 之前解析）
     */
    List<LeaderOrderListVo> selectLeaderOrders(Long leaderId, LeaderOrderListQuery query);

    /**
     * 团长端订单详情（仅所属自提点待自提/已完成订单，消费者敏感信息脱敏）
     */
    LeaderOrderDetailVo selectLeaderOrderDetail(Long sysUserId, Long orderId);
}
