package com.ddmc.service.mapper;


import com.ddmc.service.dto.mall.MallProductCardVo;
import com.ddmc.service.dto.mall.MallProductQuery;
import com.ddmc.service.dto.product.ProductListQuery;
import com.ddmc.service.dto.product.ProductListVo;
import com.ddmc.service.model.DdProductSpu;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;


/**
 * 商品SPU表 Mapper（jsj-service）
 *
 * <p>自定义 SQL 见 resources/mapper/dd/DdProductSpuMapper.xml</p>
 *
 * @author 
 * @since 2026-12-25
 */
@Mapper
public interface DdProductSpuMapper extends BaseMapper<DdProductSpu> {

    /**
     * 统计分类下未删除的商品数量
     */
    long countByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 统计分类下已上架（publish_status = 1）的未删除商品数量
     */
    long countOnlineByCategoryId(@Param("categoryId") Long categoryId);

    /**
     * 统计商品编码占用数量（包含已逻辑删除的数据，用于识别表唯一约束冲突）
     */
    int countBySpuCodeIgnoreDelete(@Param("spuCode") String spuCode, @Param("excludeId") Long excludeId);

    /**
     * 商品列表查询（含分类名称、封面图、启用SKU价格区间），分页由 PageHelper 在管理端控制
     */
    List<ProductListVo> selectProductList(@Param("query") ProductListQuery query);

    /**
     * 加行锁读取商品（SELECT ... FOR UPDATE），商品编辑与库存变动统一先锁定商品行，避免并发修改/删除SKU与创建库存记录
     */
    DdProductSpu lockById(@Param("id") Long id);

    /**
     * 消费者端首页推荐商品：已上架、未删除、推荐、所属分类有效且存在启用SKU
     */
    List<MallProductCardVo> selectRecommendProducts(@Param("categoryIds") List<Long> categoryIds,
                                                    @Param("limit") int limit);

    /**
     * 消费者端商品分页列表（分类浏览 / 关键词搜索 / 价格排序），使用 MyBatis-Plus 分页
     */
    IPage<MallProductCardVo> selectMallProductPage(IPage<MallProductCardVo> page,
                                                   @Param("query") MallProductQuery query);

    /**
     * 批量查询商城可见商品ID（未删除、已上架、所属分类有效且存在启用SKU），用于统一轮播图目标有效性判断
     */
    List<Long> selectVisibleIdsByIds(@Param("ids") List<Long> ids,
                                     @Param("categoryIds") List<Long> categoryIds);

}
