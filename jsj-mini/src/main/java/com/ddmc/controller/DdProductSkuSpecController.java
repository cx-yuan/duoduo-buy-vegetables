package com.ddmc.controller;



import com.ddmc.service.service.IDdProductSkuSpecService;
import com.ddmc.service.model.DdProductSkuSpec;
import com.ddmc.service.dto.DdProductSkuSpecDto;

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
@RequestMapping("/dd/product/sku/spec")
@Api(value = "")
@Slf4j
public class DdProductSkuSpecController {

    @Resource
    private IDdProductSkuSpecService  iDdProductSkuSpecService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductSkuSpec>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductSkuSpec> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductSkuSpec> lambda = new QueryWrapper<DdProductSkuSpec>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductSkuSpec::getIsDelete,0);
        IPage<DdProductSkuSpec> pages =  iDdProductSkuSpecService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductSkuSpec> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductSkuSpec> wrapper = new QueryWrapper<DdProductSkuSpec>()
                            .lambda().eq(DdProductSkuSpec::getId,id).eq(DdProductSkuSpec::getIsDelete,0);
        return R.ok(iDdProductSkuSpecService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductSkuSpec> query = new QueryWrapper<DdProductSkuSpec>().lambda().eq(DdProductSkuSpec::getId, id).eq(DdProductSkuSpec::getIsDelete, 0);
        DdProductSkuSpec ddProductSkuSpec = iDdProductSkuSpecService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductSkuSpec)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductSkuSpec.setIsDelete(1);
        iDdProductSkuSpecService.updateById(ddProductSkuSpec);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductSkuSpecDto ddProductSkuSpecDto){
        if (CollectionUtils.isEmpty(ddProductSkuSpecDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductSkuSpec> list = new ArrayList<>();
        ddProductSkuSpecDto.getIdList().stream().forEach(id ->{
        DdProductSkuSpec ddProductSkuSpec = iDdProductSkuSpecService.getById(id);
            if (ObjectUtils.isEmpty(ddProductSkuSpec)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductSkuSpec.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductSkuSpec.setIsDelete(1);
            list.add(ddProductSkuSpec);
        });
        iDdProductSkuSpecService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductSkuSpecDto ddProductSkuSpecDto){
        Long id = iDdProductSkuSpecService.addOrUpdate(ddProductSkuSpecDto);
        return R.ok(id);
    }

}
