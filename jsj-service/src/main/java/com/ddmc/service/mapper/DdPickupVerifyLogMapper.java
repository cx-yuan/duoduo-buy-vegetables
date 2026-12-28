package com.ddmc.service.mapper;


import com.ddmc.service.dto.verify.AdminVerifyLogDetailVo;
import com.ddmc.service.dto.verify.AdminVerifyLogListVo;
import com.ddmc.service.dto.verify.AdminVerifyLogQuery;
import com.ddmc.service.dto.verify.LeaderVerifyLogDetailVo;
import com.ddmc.service.dto.verify.LeaderVerifyLogListVo;
import com.ddmc.service.dto.verify.LeaderVerifyLogQuery;
import com.ddmc.service.model.DdPickupVerifyLog;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 提货核销记录表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdPickupVerifyLogMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdPickupVerifyLogMapper extends BaseMapper<DdPickupVerifyLog> {

    /**
     * 按订单ID查询核销记录（uk_pickup_verify_order 唯一；包含逻辑删除记录以符合唯一索引语义）
     */
    DdPickupVerifyLog selectByOrderId(@Param("orderId") Long orderId);

    /**
     * 团长端核销记录列表（仅本人所属自提点，提货码脱敏）
     */
    List<LeaderVerifyLogListVo> selectLeaderVerifyLogList(@Param("leaderId") Long leaderId,
                                                          @Param("query") LeaderVerifyLogQuery query);

    /**
     * 团长端核销记录基础信息（校验记录所属自提点为当前团长，提货码脱敏）
     */
    LeaderVerifyLogDetailVo selectLeaderVerifyLogDetail(@Param("logId") Long logId,
                                                        @Param("leaderId") Long leaderId);

    /**
     * 后台核销记录列表（订单编号/消费者/自提点/核销团长/核销时间范围，提货码脱敏）
     */
    List<AdminVerifyLogListVo> selectAdminVerifyLogList(@Param("query") AdminVerifyLogQuery query);

    /**
     * 后台核销记录基础信息（含核销团长信息，提货码脱敏）
     */
    AdminVerifyLogDetailVo selectAdminVerifyLogDetail(@Param("logId") Long logId);

}
