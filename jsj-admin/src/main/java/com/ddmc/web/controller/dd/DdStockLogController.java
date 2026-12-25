package com.ddmc.web.controller.dd;

import java.util.List;
import jakarta.annotation.Resource;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ddmc.common.core.controller.BaseController;
import com.ddmc.common.core.page.TableDataInfo;
import com.ddmc.service.dto.stock.StockLogListVo;
import com.ddmc.service.dto.stock.StockLogQuery;
import com.ddmc.service.service.IDdStockService;

/**
 * 库存流水（后台管理端，仅提供只读查询，不允许新增、修改、删除）
 */
@RestController
@RequestMapping("/dd/product/stockLog")
public class DdStockLogController extends BaseController
{
    @Resource
    private IDdStockService ddStockService;

    /**
     * 分页查询库存流水
     */
    @PreAuthorize("@ss.hasPermi('dd:stockLog:list')")
    @GetMapping("/list")
    public TableDataInfo list(StockLogQuery query)
    {
        startPage();
        List<StockLogListVo> list = ddStockService.selectStockLogList(query);
        return getDataTable(list);
    }
}
