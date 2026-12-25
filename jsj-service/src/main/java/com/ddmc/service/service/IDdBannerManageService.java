package com.ddmc.service.service;

import com.ddmc.service.dto.banner.BannerListQuery;
import com.ddmc.service.dto.banner.BannerListVo;
import com.ddmc.service.dto.banner.BannerSaveCommand;
import com.ddmc.service.dto.banner.BannerStatusCommand;
import com.ddmc.service.dto.banner.BannerTargetOptionVo;
import com.ddmc.service.dto.mall.ConsumerBannerVo;

import java.util.List;

/**
 * 商城轮播图管理服务（A16 平台管理 + 消费者端只读查询）
 *
 * <p>业务不变量：</p>
 * <ul>
 *     <li>跳转类型：0不跳转，1商品详情，2商品分类；不跳转时目标ID必须为空</li>
 *     <li>图片只保存相对访问路径（/profile/...），禁止外链与目录穿越</li>
 *     <li>启用轮播图时校验跳转目标有效性：商品需已上架未删除，分类需已启用且上级分类均启用</li>
 *     <li>消费者端仅返回未删除、已启用且跳转目标有效的轮播图</li>
 * </ul>
 */
public interface IDdBannerManageService {

    /**
     * 管理端轮播图列表（仅执行列表 SQL，分页由调用方控制）
     */
    List<BannerListVo> selectBannerList(BannerListQuery query);

    /**
     * 管理端轮播图详情
     */
    BannerListVo selectBannerDetail(Long id);

    /**
     * 新增或编辑轮播图，返回轮播图ID
     */
    Long saveBanner(BannerSaveCommand command);

    /**
     * 启用/停用轮播图（启用前校验跳转目标有效性）
     */
    boolean changeStatus(BannerStatusCommand command);

    /**
     * 逻辑删除轮播图
     */
    boolean deleteBanner(Long id, Long operatorId);

    /**
     * 消费者端轮播图列表（仅未删除、已启用且跳转目标有效）
     */
    List<ConsumerBannerVo> selectConsumerBanners();

    /**
     * 跳转商品选项（仅已上架且未删除商品，供选择组件使用）
     */
    List<BannerTargetOptionVo> selectProductTargetOptions(String keyword);

    /**
     * 跳转分类选项（仅启用且未删除分类，供选择组件使用）
     */
    List<BannerTargetOptionVo> selectCategoryTargetOptions();
}
