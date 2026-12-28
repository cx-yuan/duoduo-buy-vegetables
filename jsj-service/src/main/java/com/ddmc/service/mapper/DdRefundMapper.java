package com.ddmc.service.mapper;


import com.ddmc.service.dto.refund.AdminRefundDetailVo;
import com.ddmc.service.dto.refund.AdminRefundListVo;
import com.ddmc.service.dto.refund.AdminRefundQuery;
import com.ddmc.service.dto.refund.LeaderRefundDetailVo;
import com.ddmc.service.dto.refund.LeaderRefundListVo;
import com.ddmc.service.dto.refund.LeaderRefundQuery;
import com.ddmc.service.model.DdRefund;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 售后退款申请表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdRefundMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdRefundMapper extends BaseMapper<DdRefund> {

    /**
     * 加行锁读取退款记录（审核/模拟退款/幂等判断使用；统一锁顺序：先订单后退款记录）
     */
    DdRefund lockById(@Param("refundId") Long refundId);

    /**
     * 查询订单最新一条退款申请（含已拒绝/已退款）
     */
    DdRefund selectLatestByOrderId(@Param("orderId") Long orderId);

    /**
     * 批量查询各订单最新一条退款申请（列表展示售后状态，避免 N+1）
     */
    List<DdRefund> selectLatestByOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 查询订单进行中的退款申请（待审核0或审核通过1）
     */
    DdRefund selectActiveByOrderId(@Param("orderId") Long orderId);

    /**
     * 批量查询存在进行中退款申请（待审核/审核通过）的订单ID（配送批次创建校验使用）
     */
    List<Long> selectActiveOrderIds(@Param("orderIds") List<Long> orderIds);

    /**
     * 后台售后退款列表（退款单号/订单编号/消费者/自提点/退款状态/申请时间范围）
     */
    List<AdminRefundListVo> selectAdminRefundList(@Param("query") AdminRefundQuery query);

    /**
     * 后台售后退款详情基础信息（退款申请+订单+消费者+自提点快照）
     */
    AdminRefundDetailVo selectAdminRefundDetail(@Param("refundId") Long refundId);

    /**
     * 团长端售后记录列表（仅本人所属自提点）
     */
    List<LeaderRefundListVo> selectLeaderRefundList(@Param("leaderId") Long leaderId,
                                                    @Param("query") LeaderRefundQuery query);

    /**
     * 团长端售后记录详情基础信息（校验所属自提点归属）
     */
    LeaderRefundDetailVo selectLeaderRefundDetail(@Param("refundId") Long refundId,
                                                  @Param("leaderId") Long leaderId);

}
