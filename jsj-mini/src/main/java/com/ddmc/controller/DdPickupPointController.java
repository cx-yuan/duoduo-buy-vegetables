package com.ddmc.controller;



import com.ddmc.service.service.IDdPickupPointService;
import com.ddmc.service.model.DdPickupPoint;
import com.ddmc.service.dto.DdPickupPointDto;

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
@RequestMapping("/dd/pickup/point")
@Api(value = "")
@Slf4j
public class DdPickupPointController {

    @Resource
    private IDdPickupPointService  iDdPickupPointService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdPickupPoint>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdPickupPoint> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdPickupPoint> lambda = new QueryWrapper<DdPickupPoint>().lambda();
        //此处可以拼条件
        lambda.eq(DdPickupPoint::getIsDelete,0);
        IPage<DdPickupPoint> pages =  iDdPickupPointService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdPickupPoint> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdPickupPoint> wrapper = new QueryWrapper<DdPickupPoint>()
                            .lambda().eq(DdPickupPoint::getId,id).eq(DdPickupPoint::getIsDelete,0);
        return R.ok(iDdPickupPointService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdPickupPoint> query = new QueryWrapper<DdPickupPoint>().lambda().eq(DdPickupPoint::getId, id).eq(DdPickupPoint::getIsDelete, 0);
        DdPickupPoint ddPickupPoint = iDdPickupPointService.getOne(query);
        if(ObjectUtils.isEmpty(ddPickupPoint)) throw new ServiceException("该数据不存在或者已经被删除");
        ddPickupPoint.setIsDelete(1);
        iDdPickupPointService.updateById(ddPickupPoint);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdPickupPointDto ddPickupPointDto){
        if (CollectionUtils.isEmpty(ddPickupPointDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdPickupPoint> list = new ArrayList<>();
        ddPickupPointDto.getIdList().stream().forEach(id ->{
        DdPickupPoint ddPickupPoint = iDdPickupPointService.getById(id);
            if (ObjectUtils.isEmpty(ddPickupPoint)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddPickupPoint.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddPickupPoint.setIsDelete(1);
            list.add(ddPickupPoint);
        });
        iDdPickupPointService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdPickupPointDto ddPickupPointDto){
        Long id = iDdPickupPointService.addOrUpdate(ddPickupPointDto);
        return R.ok(id);
    }

}
