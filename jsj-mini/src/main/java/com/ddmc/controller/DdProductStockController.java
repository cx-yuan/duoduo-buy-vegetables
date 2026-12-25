package com.ddmc.controller;



import com.ddmc.service.service.IDdProductStockService;
import com.ddmc.service.model.DdProductStock;
import com.ddmc.service.dto.DdProductStockDto;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ddmc.util.R;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.ddmc.exception.ServiceException;
import org.springframework.transaction.annotation.Transactional;
import com.baomidou.mybatisplus.core.toolkit.ObjectUtils;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import jakarta.annotation.Resource;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author 
 * @since 2026-12-25
 */
@RestController
@RequestMapping("/dd/product/stock")
@Api(value = "")
@Slf4j
public class DdProductStockController {

    @Resource
    private IDdProductStockService  iDdProductStockService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductStock>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductStock> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductStock> lambda = new QueryWrapper<DdProductStock>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductStock::getIsDelete,0);
        IPage<DdProductStock> pages =  iDdProductStockService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductStock> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductStock> wrapper = new QueryWrapper<DdProductStock>()
                            .lambda().eq(DdProductStock::getId,id).eq(DdProductStock::getIsDelete,0);
        return R.ok(iDdProductStockService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductStock> query = new QueryWrapper<DdProductStock>().lambda().eq(DdProductStock::getId, id).eq(DdProductStock::getIsDelete, 0);
        DdProductStock ddProductStock = iDdProductStockService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductStock)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductStock.setIsDelete(1);
        iDdProductStockService.updateById(ddProductStock);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductStockDto ddProductStockDto){
        if (CollectionUtils.isEmpty(ddProductStockDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductStock> list = new ArrayList<>();
        ddProductStockDto.getIdList().stream().forEach(id ->{
        DdProductStock ddProductStock = iDdProductStockService.getById(id);
            if (ObjectUtils.isEmpty(ddProductStock)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductStock.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductStock.setIsDelete(1);
            list.add(ddProductStock);
        });
        iDdProductStockService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductStockDto ddProductStockDto){
        Long id = iDdProductStockService.addOrUpdate(ddProductStockDto);
        return R.ok(id);
    }

}
