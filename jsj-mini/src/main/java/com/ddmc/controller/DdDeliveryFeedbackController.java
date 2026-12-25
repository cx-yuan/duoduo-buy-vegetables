package com.ddmc.controller;



import com.ddmc.service.service.IDdDeliveryFeedbackService;
import com.ddmc.service.model.DdDeliveryFeedback;
import com.ddmc.service.dto.DdDeliveryFeedbackDto;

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
@RequestMapping("/dd/delivery/feedback")
@Api(value = "")
@Slf4j
public class DdDeliveryFeedbackController {

    @Resource
    private IDdDeliveryFeedbackService  iDdDeliveryFeedbackService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdDeliveryFeedback>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdDeliveryFeedback> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdDeliveryFeedback> lambda = new QueryWrapper<DdDeliveryFeedback>().lambda();
        //此处可以拼条件
        lambda.eq(DdDeliveryFeedback::getIsDelete,0);
        IPage<DdDeliveryFeedback> pages =  iDdDeliveryFeedbackService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdDeliveryFeedback> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdDeliveryFeedback> wrapper = new QueryWrapper<DdDeliveryFeedback>()
                            .lambda().eq(DdDeliveryFeedback::getId,id).eq(DdDeliveryFeedback::getIsDelete,0);
        return R.ok(iDdDeliveryFeedbackService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdDeliveryFeedback> query = new QueryWrapper<DdDeliveryFeedback>().lambda().eq(DdDeliveryFeedback::getId, id).eq(DdDeliveryFeedback::getIsDelete, 0);
        DdDeliveryFeedback ddDeliveryFeedback = iDdDeliveryFeedbackService.getOne(query);
        if(ObjectUtils.isEmpty(ddDeliveryFeedback)) throw new ServiceException("该数据不存在或者已经被删除");
        ddDeliveryFeedback.setIsDelete(1);
        iDdDeliveryFeedbackService.updateById(ddDeliveryFeedback);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdDeliveryFeedbackDto ddDeliveryFeedbackDto){
        if (CollectionUtils.isEmpty(ddDeliveryFeedbackDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdDeliveryFeedback> list = new ArrayList<>();
        ddDeliveryFeedbackDto.getIdList().stream().forEach(id ->{
        DdDeliveryFeedback ddDeliveryFeedback = iDdDeliveryFeedbackService.getById(id);
            if (ObjectUtils.isEmpty(ddDeliveryFeedback)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddDeliveryFeedback.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddDeliveryFeedback.setIsDelete(1);
            list.add(ddDeliveryFeedback);
        });
        iDdDeliveryFeedbackService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdDeliveryFeedbackDto ddDeliveryFeedbackDto){
        Long id = iDdDeliveryFeedbackService.addOrUpdate(ddDeliveryFeedbackDto);
        return R.ok(id);
    }

}
