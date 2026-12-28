package com.ddmc.service.mapper;


import com.ddmc.service.dto.order.AdminOrderListQuery;
import com.ddmc.service.dto.order.AdminOrderListVo;
import com.ddmc.service.model.DdOrder;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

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

}
