package com.ddmc.controller;



import com.ddmc.service.service.IDdProductImageService;
import com.ddmc.service.model.DdProductImage;
import com.ddmc.service.dto.DdProductImageDto;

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
@RequestMapping("/dd/product/image")
@Api(value = "")
@Slf4j
public class DdProductImageController {

    @Resource
    private IDdProductImageService  iDdProductImageService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductImage>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductImage> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductImage> lambda = new QueryWrapper<DdProductImage>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductImage::getIsDelete,0);
        IPage<DdProductImage> pages =  iDdProductImageService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductImage> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductImage> wrapper = new QueryWrapper<DdProductImage>()
                            .lambda().eq(DdProductImage::getId,id).eq(DdProductImage::getIsDelete,0);
        return R.ok(iDdProductImageService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductImage> query = new QueryWrapper<DdProductImage>().lambda().eq(DdProductImage::getId, id).eq(DdProductImage::getIsDelete, 0);
        DdProductImage ddProductImage = iDdProductImageService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductImage)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductImage.setIsDelete(1);
        iDdProductImageService.updateById(ddProductImage);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductImageDto ddProductImageDto){
        if (CollectionUtils.isEmpty(ddProductImageDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductImage> list = new ArrayList<>();
        ddProductImageDto.getIdList().stream().forEach(id ->{
        DdProductImage ddProductImage = iDdProductImageService.getById(id);
            if (ObjectUtils.isEmpty(ddProductImage)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductImage.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductImage.setIsDelete(1);
            list.add(ddProductImage);
        });
        iDdProductImageService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductImageDto ddProductImageDto){
        Long id = iDdProductImageService.addOrUpdate(ddProductImageDto);
        return R.ok(id);
    }

}
