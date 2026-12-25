package com.ddmc.controller;



import com.ddmc.service.service.IDdPickupVerifyLogService;
import com.ddmc.service.model.DdPickupVerifyLog;
import com.ddmc.service.dto.DdPickupVerifyLogDto;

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
@RequestMapping("/dd/pickup/verify/log")
@Api(value = "")
@Slf4j
public class DdPickupVerifyLogController {

    @Resource
    private IDdPickupVerifyLogService  iDdPickupVerifyLogService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdPickupVerifyLog>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdPickupVerifyLog> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdPickupVerifyLog> lambda = new QueryWrapper<DdPickupVerifyLog>().lambda();
        //此处可以拼条件
        lambda.eq(DdPickupVerifyLog::getIsDelete,0);
        IPage<DdPickupVerifyLog> pages =  iDdPickupVerifyLogService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdPickupVerifyLog> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdPickupVerifyLog> wrapper = new QueryWrapper<DdPickupVerifyLog>()
                            .lambda().eq(DdPickupVerifyLog::getId,id).eq(DdPickupVerifyLog::getIsDelete,0);
        return R.ok(iDdPickupVerifyLogService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdPickupVerifyLog> query = new QueryWrapper<DdPickupVerifyLog>().lambda().eq(DdPickupVerifyLog::getId, id).eq(DdPickupVerifyLog::getIsDelete, 0);
        DdPickupVerifyLog ddPickupVerifyLog = iDdPickupVerifyLogService.getOne(query);
        if(ObjectUtils.isEmpty(ddPickupVerifyLog)) throw new ServiceException("该数据不存在或者已经被删除");
        ddPickupVerifyLog.setIsDelete(1);
        iDdPickupVerifyLogService.updateById(ddPickupVerifyLog);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdPickupVerifyLogDto ddPickupVerifyLogDto){
        if (CollectionUtils.isEmpty(ddPickupVerifyLogDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdPickupVerifyLog> list = new ArrayList<>();
        ddPickupVerifyLogDto.getIdList().stream().forEach(id ->{
        DdPickupVerifyLog ddPickupVerifyLog = iDdPickupVerifyLogService.getById(id);
            if (ObjectUtils.isEmpty(ddPickupVerifyLog)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddPickupVerifyLog.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddPickupVerifyLog.setIsDelete(1);
            list.add(ddPickupVerifyLog);
        });
        iDdPickupVerifyLogService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdPickupVerifyLogDto ddPickupVerifyLogDto){
        Long id = iDdPickupVerifyLogService.addOrUpdate(ddPickupVerifyLogDto);
        return R.ok(id);
    }

}
