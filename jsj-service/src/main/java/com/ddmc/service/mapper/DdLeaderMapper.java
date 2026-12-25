package com.ddmc.service.mapper;


import com.ddmc.service.dto.leader.LeaderDetailVo;
import com.ddmc.service.dto.leader.LeaderListQuery;
import com.ddmc.service.dto.leader.LeaderListVo;
import com.ddmc.service.dto.leader.LeaderOptionVo;
import com.ddmc.service.model.DdLeader;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 社区团长表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdLeaderMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdLeaderMapper extends BaseMapper<DdLeader> {

    /**
     * 团长列表（关联 sys_user 取登录账号，子查询统计所属自提点数量）
     */
    List<LeaderListVo> selectLeaderList(@Param("query") LeaderListQuery query);

    /**
     * 团长详情（关联 sys_user 取登录账号）
     */
    LeaderDetailVo selectLeaderDetail(@Param("id") Long id);

    /**
     * 团长下拉选项（自提点负责人选择用）
     */
    List<LeaderOptionVo> selectLeaderOptions();

    /**
     * 加行锁读取团长（SELECT ... FOR UPDATE）
     */
    DdLeader lockById(@Param("id") Long id);

    /**
     * 按后台账号ID查询有效团长：要求团长未删除且启用、关联后台账号未删除且状态正常、且拥有有效的社区团长角色
     */
    DdLeader selectValidLeaderBySysUserId(@Param("userId") Long userId);

    /**
     * 统计后台账号已绑定的团长记录数量（含已逻辑删除，用于唯一约束冲突判断）
     */
    int countByUserId(@Param("userId") Long userId);

    /**
     * 统计团长名下启用中的自提点数量
     */
    long countEnabledPickupPoints(@Param("leaderId") Long leaderId);

    /**
     * 统计团长名下自提点关联的未完成订单数量（0待支付/1待配送/2配送中/3待自提）
     */
    long countPendingOrders(@Param("leaderId") Long leaderId);

    /**
     * 校验团长有效：未删除、启用中，且关联后台账号未删除、状态正常并拥有有效的社区团长角色
     */
    int countValidLeaderAccount(@Param("leaderId") Long leaderId);

}
