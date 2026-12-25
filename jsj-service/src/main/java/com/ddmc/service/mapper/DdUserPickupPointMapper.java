package com.ddmc.service.mapper;


import com.ddmc.service.model.DdUserPickupPoint;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;


/**
 * 用户常用自提点表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdUserPickupPointMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdUserPickupPointMapper extends BaseMapper<DdUserPickupPoint> {

    /**
     * 加行锁读取用户当前常用自提点记录（SELECT ... FOR UPDATE），避免并发选择产生重复记录
     */
    DdUserPickupPoint lockByUserId(@Param("userId") Long userId);

}
