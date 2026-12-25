package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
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
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.common.enums.BusinessType;
import com.ddmc.common.utils.html.HtmlSanitizer;
import com.ddmc.service.dto.product.ProductDetailVo;
import com.ddmc.service.dto.product.ProductListQuery;
import com.ddmc.service.dto.product.ProductListVo;
import com.ddmc.service.dto.product.ProductSaveCommand;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.service.IDdProductCategoryService;
import com.ddmc.service.service.IDdProductService;

/**
 * 商品管理（后台管理端）
 *
 * <p>商品聚合（SPU / 规格 / 规格值 / SKU / 图片）的业务校验与事务统一由 jsj-service 的
 * IDdProductService 完成，本控制器只负责分页、权限校验与操作上下文注入。</p>
 */
@RestController
@RequestMapping("/dd/product/spu")
public class DdProductController extends BaseController
{
    @Resource
    private IDdProductService ddProductService;

    @Resource
    private IDdProductCategoryService ddProductCategoryService;

    /**
     * 分页查询商品列表
     */
    @PreAuthorize("@ss.hasPermi('dd:product:list')")
    @GetMapping("/list")
    public TableDataInfo list(ProductListQuery query)
    {
        // 分类及子分类ID解析会执行查询，必须在开启分页之前完成，保证分页作用于商品列表 SQL
        ddProductService.prepareQuery(query);
        startPage();
        List<ProductListVo> list = ddProductService.selectProductList(query);
        return getDataTable(list);
    }

    /**
     * 商品分类下拉选项（编辑页/列表筛选用）
     */
    @PreAuthorize("@ss.hasPermi('dd:product:list')")
    @GetMapping("/categoryOptions")
    public AjaxResult categoryOptions()
    {
        return success(ddProductCategoryService.selectCategoryList(new DdProductCategory()));
    }

    /**
     * 查询商品详情（只读）
     */
    @PreAuthorize("@ss.hasPermi('dd:product:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        ProductDetailVo detail = ddProductService.selectProductDetail(id);
        return success(detail);
    }

    /**
     * 新增商品
     */
    @PreAuthorize("@ss.hasPermi('dd:product:add')")
    @Log(title = "商品管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody ProductSaveCommand command)
    {
        command.setId(null);
        command.setOperatorId(getUserId());
        // 富文本详情统一净化，防止存储型 XSS
        command.setDetailContent(HtmlSanitizer.cleanRichText(command.getDetailContent()));
        Long id = ddProductService.saveProduct(command);
        return success(id);
    }

    /**
     * 编辑商品
     */
    @PreAuthorize("@ss.hasPermi('dd:product:edit')")
    @Log(title = "商品管理", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody ProductSaveCommand command)
    {
        if (command.getId() == null)
        {
            return error("商品ID不能为空");
        }
        command.setOperatorId(getUserId());
        // 富文本详情统一净化，防止存储型 XSS
        command.setDetailContent(HtmlSanitizer.cleanRichText(command.getDetailContent()));
        ddProductService.saveProduct(command);
        return success();
    }

    /**
     * 上架/下架商品
     */
    @PreAuthorize("@ss.hasPermi('dd:product:publish')")
    @Log(title = "商品上下架", businessType = BusinessType.UPDATE)
    @PutMapping("/changePublishStatus")
    public AjaxResult changePublishStatus(@RequestBody ProductSaveCommand command)
    {
        if (command.getId() == null || command.getPublishStatus() == null)
        {
            return error("商品ID和上下架状态不能为空");
        }
        return toAjax(ddProductService.changePublishStatus(command.getId(), command.getPublishStatus(), getUserId()));
    }

    /**
     * 推荐/取消推荐商品
     */
    @PreAuthorize("@ss.hasPermi('dd:product:edit')")
    @Log(title = "商品推荐", businessType = BusinessType.UPDATE)
    @PutMapping("/changeRecommend")
    public AjaxResult changeRecommend(@RequestBody ProductSaveCommand command)
    {
        if (command.getId() == null || command.getIsRecommend() == null)
        {
            return error("商品ID和推荐状态不能为空");
        }
        return toAjax(ddProductService.changeRecommend(command.getId(), command.getIsRecommend(), getUserId()));
    }
}
