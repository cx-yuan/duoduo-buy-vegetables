package com.ddmc.controller;



import com.ddmc.service.service.IDdDeliveryBatchOrderService;
import com.ddmc.service.model.DdDeliveryBatchOrder;
import com.ddmc.service.dto.DdDeliveryBatchOrderDto;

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
@RequestMapping("/dd/delivery/batch/order")
@Api(value = "")
@Slf4j
public class DdDeliveryBatchOrderController {

    @Resource
    private IDdDeliveryBatchOrderService  iDdDeliveryBatchOrderService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdDeliveryBatchOrder>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdDeliveryBatchOrder> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdDeliveryBatchOrder> lambda = new QueryWrapper<DdDeliveryBatchOrder>().lambda();
        //此处可以拼条件
        lambda.eq(DdDeliveryBatchOrder::getIsDelete,0);
        IPage<DdDeliveryBatchOrder> pages =  iDdDeliveryBatchOrderService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdDeliveryBatchOrder> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdDeliveryBatchOrder> wrapper = new QueryWrapper<DdDeliveryBatchOrder>()
                            .lambda().eq(DdDeliveryBatchOrder::getId,id).eq(DdDeliveryBatchOrder::getIsDelete,0);
        return R.ok(iDdDeliveryBatchOrderService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdDeliveryBatchOrder> query = new QueryWrapper<DdDeliveryBatchOrder>().lambda().eq(DdDeliveryBatchOrder::getId, id).eq(DdDeliveryBatchOrder::getIsDelete, 0);
        DdDeliveryBatchOrder ddDeliveryBatchOrder = iDdDeliveryBatchOrderService.getOne(query);
        if(ObjectUtils.isEmpty(ddDeliveryBatchOrder)) throw new ServiceException("该数据不存在或者已经被删除");
        ddDeliveryBatchOrder.setIsDelete(1);
        iDdDeliveryBatchOrderService.updateById(ddDeliveryBatchOrder);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdDeliveryBatchOrderDto ddDeliveryBatchOrderDto){
        if (CollectionUtils.isEmpty(ddDeliveryBatchOrderDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdDeliveryBatchOrder> list = new ArrayList<>();
        ddDeliveryBatchOrderDto.getIdList().stream().forEach(id ->{
        DdDeliveryBatchOrder ddDeliveryBatchOrder = iDdDeliveryBatchOrderService.getById(id);
            if (ObjectUtils.isEmpty(ddDeliveryBatchOrder)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddDeliveryBatchOrder.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddDeliveryBatchOrder.setIsDelete(1);
            list.add(ddDeliveryBatchOrder);
        });
        iDdDeliveryBatchOrderService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdDeliveryBatchOrderDto ddDeliveryBatchOrderDto){
        Long id = iDdDeliveryBatchOrderService.addOrUpdate(ddDeliveryBatchOrderDto);
        return R.ok(id);
    }

}
