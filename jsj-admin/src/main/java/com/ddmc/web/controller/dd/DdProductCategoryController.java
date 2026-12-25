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
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.annotation.Log;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.domain.AjaxResult;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.service.dto.DdProductCategoryDto;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.service.IDdProductCategoryService;

/**
 * 商品分类管理（后台管理端）
 *
 * <p>业务校验统一由 jsj-service 的 IDdProductCategoryService 完成，本控制器只负责
 * 协议转换、权限校验与操作上下文注入。</p>
 */
@RestController
@RequestMapping("/dd/product/category")
public class DdProductCategoryController extends BaseController
{
    @Resource
    private IDdProductCategoryService ddProductCategoryService;

    /**
     * 查询分类列表（支持分类名称、状态过滤，前端据此组装树形表格）
     */
    @PreAuthorize("@ss.hasPermi('dd:category:list')")
    @GetMapping("/list")
    public AjaxResult list(DdProductCategory query)
    {
        List<DdProductCategory> list = ddProductCategoryService.selectCategoryList(query);
        return success(list);
    }

    /**
     * 查询可作为父分类的列表（排除自身及其下级分类）
     */
    @PreAuthorize("@ss.hasPermi('dd:category:list')")
    @GetMapping("/list/exclude/{id}")
    public AjaxResult excludeChild(@PathVariable("id") Long id)
    {
        return success(ddProductCategoryService.selectParentCandidateList(id));
    }

    /**
     * 查询分类详情
     */
    @PreAuthorize("@ss.hasPermi('dd:category:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(ddProductCategoryService.selectCategoryDetail(id));
    }

    /**
     * 新增分类（parentId 为 0 表示根分类）
     */
    @PreAuthorize("@ss.hasPermi('dd:category:add')")
    @Log(title = "商品分类", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody DdProductCategoryDto dto)
    {
        dto.setId(null);
        dto.setCreateBy(getUserId());
        dto.setUpdateBy(getUserId());
        Long id = ddProductCategoryService.addOrUpdate(dto);
        return toAjax(id != null);
    }

    /**
     * 修改分类
     */
    @PreAuthorize("@ss.hasPermi('dd:category:edit')")
    @Log(title = "商品分类", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody DdProductCategoryDto dto)
    {
        if (dto.getId() == null)
        {
            return error("分类ID不能为空");
        }
        dto.setUpdateBy(getUserId());
        ddProductCategoryService.addOrUpdate(dto);
        return success();
    }

    /**
     * 启用/停用分类
     */
    @PreAuthorize("@ss.hasPermi('dd:category:edit')")
    @Log(title = "商品分类", businessType = BusinessType.UPDATE)
    @PutMapping("/changeStatus")
    public AjaxResult changeStatus(@RequestBody DdProductCategoryDto dto)
    {
        if (dto.getId() == null || dto.getStatus() == null)
        {
            return error("分类ID和状态不能为空");
        }
        return toAjax(ddProductCategoryService.changeStatus(dto.getId(), dto.getStatus(), getUserId()));
    }

    /**
     * 删除分类（逻辑删除）
     */
    @PreAuthorize("@ss.hasPermi('dd:category:remove')")
    @Log(title = "商品分类", businessType = BusinessType.DELETE)
    @DeleteMapping("/{id}")
    public AjaxResult remove(@PathVariable("id") Long id)
    {
        return toAjax(ddProductCategoryService.deleteCategory(id, getUserId()));
    }
}
