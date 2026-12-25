package com.ddmc.controller;



import com.ddmc.service.service.IDdLeaderService;
import com.ddmc.service.model.DdLeader;
import com.ddmc.service.dto.DdLeaderDto;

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
@RequestMapping("/dd/leader")
@Api(value = "")
@Slf4j
public class DdLeaderController {

    @Resource
    private IDdLeaderService  iDdLeaderService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdLeader>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdLeader> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdLeader> lambda = new QueryWrapper<DdLeader>().lambda();
        //此处可以拼条件
        lambda.eq(DdLeader::getIsDelete,0);
        IPage<DdLeader> pages =  iDdLeaderService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdLeader> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdLeader> wrapper = new QueryWrapper<DdLeader>()
                            .lambda().eq(DdLeader::getId,id).eq(DdLeader::getIsDelete,0);
        return R.ok(iDdLeaderService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdLeader> query = new QueryWrapper<DdLeader>().lambda().eq(DdLeader::getId, id).eq(DdLeader::getIsDelete, 0);
        DdLeader ddLeader = iDdLeaderService.getOne(query);
        if(ObjectUtils.isEmpty(ddLeader)) throw new ServiceException("该数据不存在或者已经被删除");
        ddLeader.setIsDelete(1);
        iDdLeaderService.updateById(ddLeader);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdLeaderDto ddLeaderDto){
        if (CollectionUtils.isEmpty(ddLeaderDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdLeader> list = new ArrayList<>();
        ddLeaderDto.getIdList().stream().forEach(id ->{
        DdLeader ddLeader = iDdLeaderService.getById(id);
            if (ObjectUtils.isEmpty(ddLeader)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddLeader.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddLeader.setIsDelete(1);
            list.add(ddLeader);
        });
        iDdLeaderService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdLeaderDto ddLeaderDto){
        Long id = iDdLeaderService.addOrUpdate(ddLeaderDto);
        return R.ok(id);
    }

}
