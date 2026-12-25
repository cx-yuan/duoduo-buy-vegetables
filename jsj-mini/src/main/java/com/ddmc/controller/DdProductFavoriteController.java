package com.ddmc.controller;



import com.ddmc.service.service.IDdProductFavoriteService;
import com.ddmc.service.model.DdProductFavorite;
import com.ddmc.service.dto.DdProductFavoriteDto;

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
@RequestMapping("/dd/product/favorite")
@Api(value = "")
@Slf4j
public class DdProductFavoriteController {

    @Resource
    private IDdProductFavoriteService  iDdProductFavoriteService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductFavorite>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductFavorite> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductFavorite> lambda = new QueryWrapper<DdProductFavorite>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductFavorite::getIsDelete,0);
        IPage<DdProductFavorite> pages =  iDdProductFavoriteService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductFavorite> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductFavorite> wrapper = new QueryWrapper<DdProductFavorite>()
                            .lambda().eq(DdProductFavorite::getId,id).eq(DdProductFavorite::getIsDelete,0);
        return R.ok(iDdProductFavoriteService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductFavorite> query = new QueryWrapper<DdProductFavorite>().lambda().eq(DdProductFavorite::getId, id).eq(DdProductFavorite::getIsDelete, 0);
        DdProductFavorite ddProductFavorite = iDdProductFavoriteService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductFavorite)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductFavorite.setIsDelete(1);
        iDdProductFavoriteService.updateById(ddProductFavorite);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductFavoriteDto ddProductFavoriteDto){
        if (CollectionUtils.isEmpty(ddProductFavoriteDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductFavorite> list = new ArrayList<>();
        ddProductFavoriteDto.getIdList().stream().forEach(id ->{
        DdProductFavorite ddProductFavorite = iDdProductFavoriteService.getById(id);
            if (ObjectUtils.isEmpty(ddProductFavorite)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductFavorite.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductFavorite.setIsDelete(1);
            list.add(ddProductFavorite);
        });
        iDdProductFavoriteService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductFavoriteDto ddProductFavoriteDto){
        Long id = iDdProductFavoriteService.addOrUpdate(ddProductFavoriteDto);
        return R.ok(id);
    }

}
