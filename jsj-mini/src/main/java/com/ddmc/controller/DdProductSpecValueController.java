package com.ddmc.controller;



import com.ddmc.service.service.IDdProductSpecValueService;
import com.ddmc.service.model.DdProductSpecValue;
import com.ddmc.service.dto.DdProductSpecValueDto;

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
@RequestMapping("/dd/product/spec/value")
@Api(value = "")
@Slf4j
public class DdProductSpecValueController {

    @Resource
    private IDdProductSpecValueService  iDdProductSpecValueService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductSpecValue>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductSpecValue> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductSpecValue> lambda = new QueryWrapper<DdProductSpecValue>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductSpecValue::getIsDelete,0);
        IPage<DdProductSpecValue> pages =  iDdProductSpecValueService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductSpecValue> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductSpecValue> wrapper = new QueryWrapper<DdProductSpecValue>()
                            .lambda().eq(DdProductSpecValue::getId,id).eq(DdProductSpecValue::getIsDelete,0);
        return R.ok(iDdProductSpecValueService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductSpecValue> query = new QueryWrapper<DdProductSpecValue>().lambda().eq(DdProductSpecValue::getId, id).eq(DdProductSpecValue::getIsDelete, 0);
        DdProductSpecValue ddProductSpecValue = iDdProductSpecValueService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductSpecValue)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductSpecValue.setIsDelete(1);
        iDdProductSpecValueService.updateById(ddProductSpecValue);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductSpecValueDto ddProductSpecValueDto){
        if (CollectionUtils.isEmpty(ddProductSpecValueDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductSpecValue> list = new ArrayList<>();
        ddProductSpecValueDto.getIdList().stream().forEach(id ->{
        DdProductSpecValue ddProductSpecValue = iDdProductSpecValueService.getById(id);
            if (ObjectUtils.isEmpty(ddProductSpecValue)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductSpecValue.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductSpecValue.setIsDelete(1);
            list.add(ddProductSpecValue);
        });
        iDdProductSpecValueService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductSpecValueDto ddProductSpecValueDto){
        Long id = iDdProductSpecValueService.addOrUpdate(ddProductSpecValueDto);
        return R.ok(id);
    }

}
