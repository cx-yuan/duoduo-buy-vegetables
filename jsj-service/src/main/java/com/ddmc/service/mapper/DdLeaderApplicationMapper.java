package com.ddmc.service.mapper;


import com.ddmc.service.dto.leaderapply.LeaderApplicationDetailVo;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListQuery;
import com.ddmc.service.dto.leaderapply.LeaderApplicationListVo;
import com.ddmc.service.dto.leaderapply.MyLeaderApplicationVo;
import com.ddmc.service.model.DdLeaderApplication;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 团长入驻申请表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdLeaderApplicationMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdLeaderApplicationMapper extends BaseMapper<DdLeaderApplication> {

    /**
     * 加行锁读取申请记录（SELECT ... FOR UPDATE）
     */
    DdLeaderApplication lockById(@Param("id") Long id);

    /**
     * 平台管理员分页列表（分页由调用方 PageHelper 控制）
     */
    List<LeaderApplicationListVo> selectApplicationList(@Param("query") LeaderApplicationListQuery query);

    /**
     * 平台管理员申请详情（含审核人登录账号）
     */
    LeaderApplicationDetailVo selectApplicationDetail(@Param("id") Long id);

    /**
     * 查询用户是否存在阻断重复申请的记录（待审核=0 或 已通过=1），返回该记录状态，无则返回 null
     */
    Integer selectBlockingStatus(@Param("userId") Long userId);

    /**
     * 查询用户已审核通过的其他申请ID（加锁当前读，审核通过前复核，防止并发重复创建团长账号）
     */
    Long selectApprovedIdForUpdate(@Param("userId") Long userId, @Param("excludeId") Long excludeId);

    /**
     * 消费者端：查询本人历次申请记录（按申请时间倒序）
     */
    List<MyLeaderApplicationVo> selectMyApplications(@Param("userId") Long userId);

    /**
     * 消费者端：查询本人指定申请详情（同时按 userId 校验归属）
     */
    MyLeaderApplicationVo selectMyApplicationDetail(@Param("userId") Long userId, @Param("id") Long id);

}
