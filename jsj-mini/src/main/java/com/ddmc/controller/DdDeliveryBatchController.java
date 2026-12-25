package com.ddmc.controller;



import com.ddmc.service.service.IDdDeliveryBatchService;
import com.ddmc.service.model.DdDeliveryBatch;
import com.ddmc.service.dto.DdDeliveryBatchDto;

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
@RequestMapping("/dd/delivery/batch")
@Api(value = "")
@Slf4j
public class DdDeliveryBatchController {

    @Resource
    private IDdDeliveryBatchService  iDdDeliveryBatchService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdDeliveryBatch>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdDeliveryBatch> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdDeliveryBatch> lambda = new QueryWrapper<DdDeliveryBatch>().lambda();
        //此处可以拼条件
        lambda.eq(DdDeliveryBatch::getIsDelete,0);
        IPage<DdDeliveryBatch> pages =  iDdDeliveryBatchService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdDeliveryBatch> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdDeliveryBatch> wrapper = new QueryWrapper<DdDeliveryBatch>()
                            .lambda().eq(DdDeliveryBatch::getId,id).eq(DdDeliveryBatch::getIsDelete,0);
        return R.ok(iDdDeliveryBatchService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdDeliveryBatch> query = new QueryWrapper<DdDeliveryBatch>().lambda().eq(DdDeliveryBatch::getId, id).eq(DdDeliveryBatch::getIsDelete, 0);
        DdDeliveryBatch ddDeliveryBatch = iDdDeliveryBatchService.getOne(query);
        if(ObjectUtils.isEmpty(ddDeliveryBatch)) throw new ServiceException("该数据不存在或者已经被删除");
        ddDeliveryBatch.setIsDelete(1);
        iDdDeliveryBatchService.updateById(ddDeliveryBatch);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdDeliveryBatchDto ddDeliveryBatchDto){
        if (CollectionUtils.isEmpty(ddDeliveryBatchDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdDeliveryBatch> list = new ArrayList<>();
        ddDeliveryBatchDto.getIdList().stream().forEach(id ->{
        DdDeliveryBatch ddDeliveryBatch = iDdDeliveryBatchService.getById(id);
            if (ObjectUtils.isEmpty(ddDeliveryBatch)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddDeliveryBatch.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddDeliveryBatch.setIsDelete(1);
            list.add(ddDeliveryBatch);
        });
        iDdDeliveryBatchService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdDeliveryBatchDto ddDeliveryBatchDto){
        Long id = iDdDeliveryBatchService.addOrUpdate(ddDeliveryBatchDto);
        return R.ok(id);
    }

}
