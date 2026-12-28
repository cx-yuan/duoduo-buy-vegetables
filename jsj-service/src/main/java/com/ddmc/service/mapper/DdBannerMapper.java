package com.ddmc.service.mapper;


import com.ddmc.service.dto.banner.BannerListQuery;
import com.ddmc.service.dto.banner.BannerListVo;
import com.ddmc.service.dto.banner.BannerTargetOptionVo;
import com.ddmc.service.dto.mall.ConsumerBannerVo;
import com.ddmc.service.model.DdBanner;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 商城轮播图表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdBannerMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdBannerMapper extends BaseMapper<DdBanner> {

    /**
     * 管理端轮播图列表（标题/跳转类型/状态筛选，关联跳转目标名称与有效性）
     */
    List<BannerListVo> selectBannerList(@Param("query") BannerListQuery query);

    /**
     * 管理端轮播图详情（含跳转目标名称与有效性）
     */
    BannerListVo selectBannerDetail(@Param("id") Long id);

    /**
     * 消费者端轮播图：仅未删除、已启用且跳转目标有效，按排序值升序
     */
    List<ConsumerBannerVo> selectConsumerBanners();

    /**
     * 跳转商品选项（与商城商品可见性一致：未删除、已上架、所属分类有效且存在启用SKU，最多50条）
     */
    List<BannerTargetOptionVo> selectProductTargetOptions(@Param("keyword") String keyword,
                                                          @Param("categoryIds") List<Long> categoryIds);

}
