package com.ddmc.controller;



import com.ddmc.service.service.IDdBannerService;
import com.ddmc.service.model.DdBanner;
import com.ddmc.service.dto.DdBannerDto;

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
@RequestMapping("/dd/banner")
@Api(value = "")
@Slf4j
public class DdBannerController {

    @Resource
    private IDdBannerService  iDdBannerService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdBanner>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdBanner> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdBanner> lambda = new QueryWrapper<DdBanner>().lambda();
        //此处可以拼条件
        lambda.eq(DdBanner::getIsDelete,0);
        IPage<DdBanner> pages =  iDdBannerService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdBanner> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdBanner> wrapper = new QueryWrapper<DdBanner>()
                            .lambda().eq(DdBanner::getId,id).eq(DdBanner::getIsDelete,0);
        return R.ok(iDdBannerService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdBanner> query = new QueryWrapper<DdBanner>().lambda().eq(DdBanner::getId, id).eq(DdBanner::getIsDelete, 0);
        DdBanner ddBanner = iDdBannerService.getOne(query);
        if(ObjectUtils.isEmpty(ddBanner)) throw new ServiceException("该数据不存在或者已经被删除");
        ddBanner.setIsDelete(1);
        iDdBannerService.updateById(ddBanner);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdBannerDto ddBannerDto){
        if (CollectionUtils.isEmpty(ddBannerDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdBanner> list = new ArrayList<>();
        ddBannerDto.getIdList().stream().forEach(id ->{
        DdBanner ddBanner = iDdBannerService.getById(id);
            if (ObjectUtils.isEmpty(ddBanner)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddBanner.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddBanner.setIsDelete(1);
            list.add(ddBanner);
        });
        iDdBannerService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdBannerDto ddBannerDto){
        Long id = iDdBannerService.addOrUpdate(ddBannerDto);
        return R.ok(id);
    }

}
