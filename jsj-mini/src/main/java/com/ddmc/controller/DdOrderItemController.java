package com.ddmc.controller;



import com.ddmc.service.service.IDdOrderItemService;
import com.ddmc.service.model.DdOrderItem;
import com.ddmc.service.dto.DdOrderItemDto;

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
@RequestMapping("/dd/order/item")
@Api(value = "")
@Slf4j
public class DdOrderItemController {

    @Resource
    private IDdOrderItemService  iDdOrderItemService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdOrderItem>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdOrderItem> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdOrderItem> lambda = new QueryWrapper<DdOrderItem>().lambda();
        //此处可以拼条件
        lambda.eq(DdOrderItem::getIsDelete,0);
        IPage<DdOrderItem> pages =  iDdOrderItemService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdOrderItem> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdOrderItem> wrapper = new QueryWrapper<DdOrderItem>()
                            .lambda().eq(DdOrderItem::getId,id).eq(DdOrderItem::getIsDelete,0);
        return R.ok(iDdOrderItemService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdOrderItem> query = new QueryWrapper<DdOrderItem>().lambda().eq(DdOrderItem::getId, id).eq(DdOrderItem::getIsDelete, 0);
        DdOrderItem ddOrderItem = iDdOrderItemService.getOne(query);
        if(ObjectUtils.isEmpty(ddOrderItem)) throw new ServiceException("该数据不存在或者已经被删除");
        ddOrderItem.setIsDelete(1);
        iDdOrderItemService.updateById(ddOrderItem);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdOrderItemDto ddOrderItemDto){
        if (CollectionUtils.isEmpty(ddOrderItemDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdOrderItem> list = new ArrayList<>();
        ddOrderItemDto.getIdList().stream().forEach(id ->{
        DdOrderItem ddOrderItem = iDdOrderItemService.getById(id);
            if (ObjectUtils.isEmpty(ddOrderItem)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddOrderItem.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddOrderItem.setIsDelete(1);
            list.add(ddOrderItem);
        });
        iDdOrderItemService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdOrderItemDto ddOrderItemDto){
        Long id = iDdOrderItemService.addOrUpdate(ddOrderItemDto);
        return R.ok(id);
    }

}
