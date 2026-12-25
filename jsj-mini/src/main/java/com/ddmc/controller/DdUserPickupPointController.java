package com.ddmc.controller;



import com.ddmc.service.service.IDdUserPickupPointService;
import com.ddmc.service.model.DdUserPickupPoint;
import com.ddmc.service.dto.DdUserPickupPointDto;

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
@RequestMapping("/dd/user/pickup/point")
@Api(value = "")
@Slf4j
public class DdUserPickupPointController {

    @Resource
    private IDdUserPickupPointService  iDdUserPickupPointService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdUserPickupPoint>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdUserPickupPoint> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdUserPickupPoint> lambda = new QueryWrapper<DdUserPickupPoint>().lambda();
        //此处可以拼条件
        lambda.eq(DdUserPickupPoint::getIsDelete,0);
        IPage<DdUserPickupPoint> pages =  iDdUserPickupPointService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdUserPickupPoint> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdUserPickupPoint> wrapper = new QueryWrapper<DdUserPickupPoint>()
                            .lambda().eq(DdUserPickupPoint::getId,id).eq(DdUserPickupPoint::getIsDelete,0);
        return R.ok(iDdUserPickupPointService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdUserPickupPoint> query = new QueryWrapper<DdUserPickupPoint>().lambda().eq(DdUserPickupPoint::getId, id).eq(DdUserPickupPoint::getIsDelete, 0);
        DdUserPickupPoint ddUserPickupPoint = iDdUserPickupPointService.getOne(query);
        if(ObjectUtils.isEmpty(ddUserPickupPoint)) throw new ServiceException("该数据不存在或者已经被删除");
        ddUserPickupPoint.setIsDelete(1);
        iDdUserPickupPointService.updateById(ddUserPickupPoint);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdUserPickupPointDto ddUserPickupPointDto){
        if (CollectionUtils.isEmpty(ddUserPickupPointDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdUserPickupPoint> list = new ArrayList<>();
        ddUserPickupPointDto.getIdList().stream().forEach(id ->{
        DdUserPickupPoint ddUserPickupPoint = iDdUserPickupPointService.getById(id);
            if (ObjectUtils.isEmpty(ddUserPickupPoint)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddUserPickupPoint.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddUserPickupPoint.setIsDelete(1);
            list.add(ddUserPickupPoint);
        });
        iDdUserPickupPointService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdUserPickupPointDto ddUserPickupPointDto){
        Long id = iDdUserPickupPointService.addOrUpdate(ddUserPickupPointDto);
        return R.ok(id);
    }

}
