package com.ddmc.service.mapper;


import com.ddmc.service.dto.pickup.ConsumerPickupPointVo;
import com.ddmc.service.dto.pickup.PickupPointListQuery;
import com.ddmc.service.dto.pickup.PickupPointListVo;
import com.ddmc.service.model.DdPickupPoint;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 社区自提点表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdPickupPointMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdPickupPointMapper extends BaseMapper<DdPickupPoint> {

    /**
     * 自提点列表（关联团长与后台账号取负责人信息）
     */
    List<PickupPointListVo> selectPickupPointList(@Param("query") PickupPointListQuery query);

    /**
     * 自提点详情
     */
    PickupPointListVo selectPickupPointDetail(@Param("id") Long id);

    /**
     * 加行锁读取自提点（SELECT ... FOR UPDATE）
     */
    DdPickupPoint lockById(@Param("id") Long id);

    /**
     * 统计自提点编码占用数量（含已逻辑删除数据，唯一索引不区分 is_delete）
     */
    int countByCodeIgnoreDelete(@Param("pointCode") String pointCode, @Param("excludeId") Long excludeId);

    /**
     * 统计团长名下的自提点数量（status 为空时统计全部）
     */
    long countByLeaderId(@Param("leaderId") Long leaderId, @Param("status") Integer status);

    /**
     * 统计自提点关联的未完成订单数量（0待支付/1待配送/2配送中/3待自提）
     */
    long countPendingOrdersByPoint(@Param("pickupPointId") Long pickupPointId);

    /**
     * 查询团长负责的全部自提点（团长端 L02 / 团长详情）
     */
    List<PickupPointListVo> selectLeaderPickupPoints(@Param("leaderId") Long leaderId);

    /**
     * 消费者端可选用自提点列表（未删除、已启用、团长启用、后台账号正常且社区团长角色有效），支持名称/地区/地址关键词搜索
     */
    List<ConsumerPickupPointVo> selectAvailablePickupPoints(@Param("keyword") String keyword, @Param("userId") Long userId);

    /**
     * 查询消费者当前已选自提点信息（含可用性与已选标记；停用后仍返回以便提示重新选择）
     */
    ConsumerPickupPointVo selectConsumerPickupPoint(@Param("pickupPointId") Long pickupPointId, @Param("userId") Long userId);

    /**
     * 校验自提点可用：未删除、已启用、团长启用、后台账号正常且社区团长角色有效
     */
    int countAvailableById(@Param("pickupPointId") Long pickupPointId);

}
