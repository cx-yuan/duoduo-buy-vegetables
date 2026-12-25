package com.ddmc.controller;



import com.ddmc.service.service.IDdProductSpecService;
import com.ddmc.service.model.DdProductSpec;
import com.ddmc.service.dto.DdProductSpecDto;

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
@RequestMapping("/dd/product/spec")
@Api(value = "")
@Slf4j
public class DdProductSpecController {

    @Resource
    private IDdProductSpecService  iDdProductSpecService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductSpec>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductSpec> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductSpec> lambda = new QueryWrapper<DdProductSpec>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductSpec::getIsDelete,0);
        IPage<DdProductSpec> pages =  iDdProductSpecService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductSpec> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductSpec> wrapper = new QueryWrapper<DdProductSpec>()
                            .lambda().eq(DdProductSpec::getId,id).eq(DdProductSpec::getIsDelete,0);
        return R.ok(iDdProductSpecService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductSpec> query = new QueryWrapper<DdProductSpec>().lambda().eq(DdProductSpec::getId, id).eq(DdProductSpec::getIsDelete, 0);
        DdProductSpec ddProductSpec = iDdProductSpecService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductSpec)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductSpec.setIsDelete(1);
        iDdProductSpecService.updateById(ddProductSpec);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductSpecDto ddProductSpecDto){
        if (CollectionUtils.isEmpty(ddProductSpecDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductSpec> list = new ArrayList<>();
        ddProductSpecDto.getIdList().stream().forEach(id ->{
        DdProductSpec ddProductSpec = iDdProductSpecService.getById(id);
            if (ObjectUtils.isEmpty(ddProductSpec)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductSpec.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductSpec.setIsDelete(1);
            list.add(ddProductSpec);
        });
        iDdProductSpecService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductSpecDto ddProductSpecDto){
        Long id = iDdProductSpecService.addOrUpdate(ddProductSpecDto);
        return R.ok(id);
    }

}
