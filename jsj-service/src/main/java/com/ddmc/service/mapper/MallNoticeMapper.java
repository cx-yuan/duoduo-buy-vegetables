package com.ddmc.service.mapper;


import com.ddmc.service.dto.mall.MallNoticeDetailVo;
import com.ddmc.service.dto.mall.MallNoticeListVo;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 消费者端商城公告只读 Mapper（复用 sys_notice 表，仅读取类型为商城公告(3)且状态正常(0)的记录）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/MallNoticeMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface MallNoticeMapper {

    /**
     * 查询已启用的商城公告列表（最新在前，limit 为空时返回全部）
     */
    List<MallNoticeListVo> selectMallNoticeList(@Param("limit") Integer limit);

    /**
     * 查询指定商城公告详情（仅商城公告且状态正常）
     */
    MallNoticeDetailVo selectMallNoticeDetail(@Param("noticeId") Long noticeId);

}
