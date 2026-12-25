package com.ddmc.controller;



import com.ddmc.service.service.IDdProductStockLogService;
import com.ddmc.service.model.DdProductStockLog;
import com.ddmc.service.dto.DdProductStockLogDto;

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
@RequestMapping("/dd/product/stock/log")
@Api(value = "")
@Slf4j
public class DdProductStockLogController {

    @Resource
    private IDdProductStockLogService  iDdProductStockLogService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductStockLog>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductStockLog> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductStockLog> lambda = new QueryWrapper<DdProductStockLog>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductStockLog::getIsDelete,0);
        IPage<DdProductStockLog> pages =  iDdProductStockLogService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductStockLog> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductStockLog> wrapper = new QueryWrapper<DdProductStockLog>()
                            .lambda().eq(DdProductStockLog::getId,id).eq(DdProductStockLog::getIsDelete,0);
        return R.ok(iDdProductStockLogService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductStockLog> query = new QueryWrapper<DdProductStockLog>().lambda().eq(DdProductStockLog::getId, id).eq(DdProductStockLog::getIsDelete, 0);
        DdProductStockLog ddProductStockLog = iDdProductStockLogService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductStockLog)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductStockLog.setIsDelete(1);
        iDdProductStockLogService.updateById(ddProductStockLog);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductStockLogDto ddProductStockLogDto){
        if (CollectionUtils.isEmpty(ddProductStockLogDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductStockLog> list = new ArrayList<>();
        ddProductStockLogDto.getIdList().stream().forEach(id ->{
        DdProductStockLog ddProductStockLog = iDdProductStockLogService.getById(id);
            if (ObjectUtils.isEmpty(ddProductStockLog)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductStockLog.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductStockLog.setIsDelete(1);
            list.add(ddProductStockLog);
        });
        iDdProductStockLogService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductStockLogDto ddProductStockLogDto){
        Long id = iDdProductStockLogService.addOrUpdate(ddProductStockLogDto);
        return R.ok(id);
    }

}
