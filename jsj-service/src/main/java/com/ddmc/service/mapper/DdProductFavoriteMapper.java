package com.ddmc.service.mapper;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.ddmc.service.dto.favorite.FavoriteListVo;
import com.ddmc.service.model.DdProductFavorite;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Date;


/**
 * 商品收藏表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductFavoriteMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductFavoriteMapper extends BaseMapper<DdProductFavorite> {

    /**
     * 按用户与商品查询收藏记录（包含已逻辑删除记录，用于取消收藏后重新收藏恢复原记录）
     */
    DdProductFavorite selectByUserAndSpu(@Param("userId") Long userId, @Param("spuId") Long spuId);

    /**
     * 恢复已逻辑删除的收藏记录（不附加 is_delete = 0 条件）
     */
    int restoreFavorite(@Param("id") Long id, @Param("userId") Long userId, @Param("now") Date now);

    /**
     * 我的收藏分页列表（关联商品最新信息，分页由 MyBatis-Plus 控制；商品失效仍保留记录）
     */
    IPage<FavoriteListVo> selectFavoritePage(IPage<FavoriteListVo> page, @Param("userId") Long userId);

}
