package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.banner.BannerListQuery;
import com.ddmc.service.dto.banner.BannerListVo;
import com.ddmc.service.dto.banner.BannerSaveCommand;
import com.ddmc.service.dto.banner.BannerStatusCommand;
import com.ddmc.service.dto.banner.BannerTargetOptionVo;
import com.ddmc.service.service.IDdBannerManageService;

/**
 * 商城轮播图管理（平台管理员，A16）
 *
 * <p>业务校验与消费者端可见性过滤统一由 jsj-service 的 IDdBannerManageService 完成；
 * 本控制器只负责参数接收、权限校验、操作人注入与响应。</p>
 */
@RestController
@RequestMapping("/dd/banner")
public class DdBannerController extends BaseController
{
    @Resource
    private IDdBannerManageService bannerManageService;

    /**
     * 分页查询轮播图列表（支持标题、跳转类型、状态筛选）
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:list')")
    @GetMapping("/list")
    public TableDataInfo list(BannerListQuery query)
    {
        startPage();
        List<BannerListVo> list = bannerManageService.selectBannerList(query);
        return getDataTable(list);
    }

    /**
     * 跳转商品选项（仅已上架商品，支持关键词搜索，供选择组件使用）
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:list')")
    @GetMapping("/productOptions")
    public AjaxResult productOptions(@RequestParam(value = "keyword", required = false) String keyword)
    {
        List<BannerTargetOptionVo> options = bannerManageService.selectProductTargetOptions(keyword);
        return success(options);
    }

    /**
     * 跳转分类选项（仅启用分类，供选择组件使用）
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:list')")
    @GetMapping("/categoryOptions")
    public AjaxResult categoryOptions()
    {
        List<BannerTargetOptionVo> options = bannerManageService.selectCategoryTargetOptions();
        return success(options);
    }

    /**
     * 查询轮播图详情
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(bannerManageService.selectBannerDetail(id));
    }

    /**
     * 新增轮播图
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:add')")
    @Log(title = "轮播图管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody BannerSaveCommand command)
    {
        command.setId(null);
        command.setOperatorId(getUserId());
        Long id = bannerManageService.saveBanner(command);
        return success(id);
    }

    /**
     * 编辑轮播图
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:edit')")
    @Log(title = "轮播图管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody BannerSaveCommand command)
    {
        if (command.getId() == null)
        {
            return error("轮播图ID不能为空");
        }
        command.setOperatorId(getUserId());
        bannerManageService.saveBanner(command);
        return success();
    }

    /**
     * 启用/停用轮播图（启用时校验跳转目标有效性）
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:status')")
    @Log(title = "轮播图启停", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody BannerStatusCommand command)
    {
        if (command.getId() == null || command.getStatus() == null)
        {
            return error("轮播图ID和状态不能为空");
        }
        command.setOperatorId(getUserId());
        return toAjax(bannerManageService.changeStatus(command));
    }

    /**
     * 逻辑删除轮播图
     */
    @PreAuthorize("@ss.hasPermi('dd:banner:remove')")
    @Log(title = "轮播图管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable("id") Long id)
    {
        return toAjax(bannerManageService.deleteBanner(id, getUserId()));
    }
}
