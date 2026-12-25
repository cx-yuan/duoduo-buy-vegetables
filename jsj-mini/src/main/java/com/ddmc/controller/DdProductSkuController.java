package com.ddmc.controller;



import com.ddmc.service.service.IDdProductSkuService;
import com.ddmc.service.model.DdProductSku;
import com.ddmc.service.dto.DdProductSkuDto;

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
@RequestMapping("/dd/product/sku")
@Api(value = "")
@Slf4j
public class DdProductSkuController {

    @Resource
    private IDdProductSkuService  iDdProductSkuService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductSku>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductSku> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductSku> lambda = new QueryWrapper<DdProductSku>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductSku::getIsDelete,0);
        IPage<DdProductSku> pages =  iDdProductSkuService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductSku> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductSku> wrapper = new QueryWrapper<DdProductSku>()
                            .lambda().eq(DdProductSku::getId,id).eq(DdProductSku::getIsDelete,0);
        return R.ok(iDdProductSkuService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductSku> query = new QueryWrapper<DdProductSku>().lambda().eq(DdProductSku::getId, id).eq(DdProductSku::getIsDelete, 0);
        DdProductSku ddProductSku = iDdProductSkuService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductSku)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductSku.setIsDelete(1);
        iDdProductSkuService.updateById(ddProductSku);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductSkuDto ddProductSkuDto){
        if (CollectionUtils.isEmpty(ddProductSkuDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductSku> list = new ArrayList<>();
        ddProductSkuDto.getIdList().stream().forEach(id ->{
        DdProductSku ddProductSku = iDdProductSkuService.getById(id);
            if (ObjectUtils.isEmpty(ddProductSku)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductSku.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductSku.setIsDelete(1);
            list.add(ddProductSku);
        });
        iDdProductSkuService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductSkuDto ddProductSkuDto){
        Long id = iDdProductSkuService.addOrUpdate(ddProductSkuDto);
        return R.ok(id);
    }

}
