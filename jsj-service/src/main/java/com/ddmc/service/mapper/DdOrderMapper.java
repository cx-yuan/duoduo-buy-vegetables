package com.ddmc.service.mapper;


import com.ddmc.service.dto.delivery.LeaderOrderListQuery;
import com.ddmc.service.dto.delivery.LeaderOrderListVo;
import com.ddmc.service.dto.order.AdminOrderListQuery;
import com.ddmc.service.dto.order.AdminOrderListVo;
import com.ddmc.service.model.DdOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;


/**
 * 订单主表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdOrderMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdOrderMapper extends BaseMapper<DdOrder> {

    /**
     * 加行锁读取当前用户的订单（校验订单归属；支付/取消互斥使用）
     */
    DdOrder lockByIdAndUserId(@Param("orderId") Long orderId, @Param("userId") Long userId);

    /**
     * 按用户与客户端幂等请求标识查询订单（含幂等摘要）
     */
    DdOrder selectByUserAndRequestId(@Param("userId") Long userId,
                                     @Param("clientRequestId") String clientRequestId);

    /**
     * 后台订单列表（订单编号/消费者/自提点/状态/支付状态/下单时间/提货日期筛选，手机号由服务层脱敏）
     */
    List<AdminOrderListVo> selectAdminOrderList(@Param("query") AdminOrderListQuery query);

    /**
     * 按订单ID升序批量加行锁读取订单（配送批次创建/发货/收货统一锁顺序使用）
     */
    List<DdOrder> lockByIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 按订单ID加行锁读取订单（提货核销统一锁顺序：dd_leader -> dd_pickup_point -> dd_order）
     */
    DdOrder lockById(@Param("orderId") Long orderId);

    /**
     * 按提货码查询订单（dd_order.uk_order_pickup_code 唯一索引）
     */
    DdOrder selectByPickupCode(@Param("pickupCode") String pickupCode);

    /**
     * 统计订单关联配送批次已确认收货的数量（核销前校验订单已到货）
     */
    int countReceivedBatchByOrderId(@Param("orderId") Long orderId);

    /**
     * 统计提货码占用数量（包含已逻辑删除记录，与 uk_order_pickup_code 唯一索引语义一致）
     */
    int countByPickupCode(@Param("pickupCode") String pickupCode, @Param("excludeOrderId") Long excludeOrderId);

    /**
     * 为尚未生成提货码的订单分配提货码（不改动订单状态；提货码已存在时不覆盖）
     */
    int assignPickupCode(@Param("orderId") Long orderId,
                         @Param("pickupCode") String pickupCode,
                         @Param("operatorId") Long operatorId,
                         @Param("updateTime") Date updateTime);

    /**
     * 团长端自提订单列表（仅所属自提点的待自提/已完成订单）
     */
    List<LeaderOrderListVo> selectLeaderOrderList(@Param("leaderId") Long leaderId,
                                                  @Param("query") LeaderOrderListQuery query);

    /**
     * 团长端订单详情查询（校验订单所属自提点负责人为当前团长，且订单为待自提/已完成）
     */
    DdOrder selectLeaderOrder(@Param("orderId") Long orderId, @Param("leaderId") Long leaderId);

}
