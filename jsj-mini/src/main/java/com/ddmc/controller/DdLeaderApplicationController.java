package com.ddmc.controller;



import com.ddmc.service.service.IDdLeaderApplicationService;
import com.ddmc.service.model.DdLeaderApplication;
import com.ddmc.service.dto.DdLeaderApplicationDto;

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
@RequestMapping("/dd/leader/application")
@Api(value = "")
@Slf4j
public class DdLeaderApplicationController {

    @Resource
    private IDdLeaderApplicationService  iDdLeaderApplicationService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdLeaderApplication>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdLeaderApplication> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdLeaderApplication> lambda = new QueryWrapper<DdLeaderApplication>().lambda();
        //此处可以拼条件
        lambda.eq(DdLeaderApplication::getIsDelete,0);
        IPage<DdLeaderApplication> pages =  iDdLeaderApplicationService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdLeaderApplication> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdLeaderApplication> wrapper = new QueryWrapper<DdLeaderApplication>()
                            .lambda().eq(DdLeaderApplication::getId,id).eq(DdLeaderApplication::getIsDelete,0);
        return R.ok(iDdLeaderApplicationService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdLeaderApplication> query = new QueryWrapper<DdLeaderApplication>().lambda().eq(DdLeaderApplication::getId, id).eq(DdLeaderApplication::getIsDelete, 0);
        DdLeaderApplication ddLeaderApplication = iDdLeaderApplicationService.getOne(query);
        if(ObjectUtils.isEmpty(ddLeaderApplication)) throw new ServiceException("该数据不存在或者已经被删除");
        ddLeaderApplication.setIsDelete(1);
        iDdLeaderApplicationService.updateById(ddLeaderApplication);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdLeaderApplicationDto ddLeaderApplicationDto){
        if (CollectionUtils.isEmpty(ddLeaderApplicationDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdLeaderApplication> list = new ArrayList<>();
        ddLeaderApplicationDto.getIdList().stream().forEach(id ->{
        DdLeaderApplication ddLeaderApplication = iDdLeaderApplicationService.getById(id);
            if (ObjectUtils.isEmpty(ddLeaderApplication)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddLeaderApplication.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddLeaderApplication.setIsDelete(1);
            list.add(ddLeaderApplication);
        });
        iDdLeaderApplicationService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdLeaderApplicationDto ddLeaderApplicationDto){
        Long id = iDdLeaderApplicationService.addOrUpdate(ddLeaderApplicationDto);
        return R.ok(id);
    }

}
