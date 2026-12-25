package com.ddmc.controller;



import com.ddmc.service.service.IDdCartItemService;
import com.ddmc.service.model.DdCartItem;
import com.ddmc.service.dto.DdCartItemDto;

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
@RequestMapping("/dd/cart/item")
@Api(value = "")
@Slf4j
public class DdCartItemController {

    @Resource
    private IDdCartItemService  iDdCartItemService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdCartItem>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdCartItem> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdCartItem> lambda = new QueryWrapper<DdCartItem>().lambda();
        //此处可以拼条件
        lambda.eq(DdCartItem::getIsDelete,0);
        IPage<DdCartItem> pages =  iDdCartItemService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdCartItem> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdCartItem> wrapper = new QueryWrapper<DdCartItem>()
                            .lambda().eq(DdCartItem::getId,id).eq(DdCartItem::getIsDelete,0);
        return R.ok(iDdCartItemService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdCartItem> query = new QueryWrapper<DdCartItem>().lambda().eq(DdCartItem::getId, id).eq(DdCartItem::getIsDelete, 0);
        DdCartItem ddCartItem = iDdCartItemService.getOne(query);
        if(ObjectUtils.isEmpty(ddCartItem)) throw new ServiceException("该数据不存在或者已经被删除");
        ddCartItem.setIsDelete(1);
        iDdCartItemService.updateById(ddCartItem);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdCartItemDto ddCartItemDto){
        if (CollectionUtils.isEmpty(ddCartItemDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdCartItem> list = new ArrayList<>();
        ddCartItemDto.getIdList().stream().forEach(id ->{
        DdCartItem ddCartItem = iDdCartItemService.getById(id);
            if (ObjectUtils.isEmpty(ddCartItem)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddCartItem.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddCartItem.setIsDelete(1);
            list.add(ddCartItem);
        });
        iDdCartItemService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdCartItemDto ddCartItemDto){
        Long id = iDdCartItemService.addOrUpdate(ddCartItemDto);
        return R.ok(id);
    }

}
