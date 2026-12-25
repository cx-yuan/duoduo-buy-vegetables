package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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
import com.ddmc.service.dto.stock.StockAdjustCommand;
import com.ddmc.service.dto.stock.StockChangeResultVo;
import com.ddmc.service.dto.stock.StockInboundCommand;
import com.ddmc.service.dto.stock.StockInitCommand;
import com.ddmc.service.dto.stock.StockListQuery;
import com.ddmc.service.dto.stock.StockListVo;
import com.ddmc.service.dto.stock.StockWarningCommand;
import com.ddmc.service.model.DdProductCategory;
import com.ddmc.service.service.IDdProductCategoryService;
import com.ddmc.service.service.IDdStockService;

/**
 * 库存管理（后台管理端）
 *
 * <p>库存业务校验、事务与并发控制统一由 jsj-service 的 IDdStockService 完成，
 * 本控制器只负责参数接收、权限校验、操作人注入与响应。</p>
 */
@RestController
@RequestMapping("/dd/product/stock")
public class DdStockController extends BaseController
{
    @Resource
    private IDdStockService ddStockService;

    @Resource
    private IDdProductCategoryService ddProductCategoryService;

    /**
     * 商品分类下拉选项（库存列表筛选用）
     */
    @PreAuthorize("@ss.hasPermi('dd:stock:query')")
    @GetMapping("/categoryOptions")
    public AjaxResult categoryOptions()
    {
        return success(ddProductCategoryService.selectCategoryList(new DdProductCategory()));
    }

    /**
     * 分页查询库存列表（以SKU为主，未初始化库存的SKU同样返回）
     */
    @PreAuthorize("@ss.hasPermi('dd:stock:query')")
    @GetMapping("/list")
    public TableDataInfo list(StockListQuery query)
    {
        // 分类及子分类ID解析会执行查询，必须在开启分页之前完成
        ddStockService.prepareQuery(query);
        startPage();
        List<StockListVo> list = ddStockService.selectStockList(query);
        return getDataTable(list);
    }

    /**
     * 库存初始化
     */
    @PreAuthorize("@ss.hasPermi('dd:stock:init')")
    @Log(title = "库存初始化", businessType = BusinessType.INSERT)
    @PostMapping("/init")
    public AjaxResult init(@RequestBody StockInitCommand command)
    {
        command.setOperatorId(getUserId());
        StockChangeResultVo result = ddStockService.initStock(command);
        return success(result);
    }

    /**
     * 商品入库
     */
    @PreAuthorize("@ss.hasPermi('dd:stock:inbound')")
    @Log(title = "商品入库", businessType = BusinessType.UPDATE)
    @PostMapping("/inbound")
    public AjaxResult inbound(@RequestBody StockInboundCommand command)
    {
        command.setOperatorId(getUserId());
        StockChangeResultVo result = ddStockService.inbound(command);
        return success(result);
    }

    /**
     * 盘点调整
     */
    @PreAuthorize("@ss.hasPermi('dd:stock:adjust')")
    @Log(title = "盘点调整", businessType = BusinessType.UPDATE)
    @PostMapping("/adjust")
    public AjaxResult adjust(@RequestBody StockAdjustCommand command)
    {
        command.setOperatorId(getUserId());
        StockChangeResultVo result = ddStockService.adjust(command);
        return success(result);
    }

    /**
     * 设置/修改库存预警数量
     */
    @PreAuthorize("@ss.hasPermi('dd:stock:warning')")
    @Log(title = "库存预警设置", businessType = BusinessType.UPDATE)
    @PutMapping("/warning")
    public AjaxResult warning(@RequestBody StockWarningCommand command)
    {
        command.setOperatorId(getUserId());
        return toAjax(ddStockService.updateWarning(command));
    }
}
