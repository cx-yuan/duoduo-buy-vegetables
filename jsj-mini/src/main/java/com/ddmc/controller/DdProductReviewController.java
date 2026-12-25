package com.ddmc.controller;



import com.ddmc.service.service.IDdProductReviewService;
import com.ddmc.service.model.DdProductReview;
import com.ddmc.service.dto.DdProductReviewDto;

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
@RequestMapping("/dd/product/review")
@Api(value = "")
@Slf4j
public class DdProductReviewController {

    @Resource
    private IDdProductReviewService  iDdProductReviewService;

    @ApiOperation(value = "分页查询")
    @GetMapping("/getByPage")
    public R<IPage<DdProductReview>> getListByPage(
        @RequestParam(value = "currentPage", required = false, defaultValue = "1")Integer currentPage,
        @RequestParam(value = "pageSize", required = false, defaultValue = "10") Integer pageSize){
        //构建分页
        Page<DdProductReview> page = new Page<>(currentPage, pageSize);
        LambdaQueryWrapper<DdProductReview> lambda = new QueryWrapper<DdProductReview>().lambda();
        //此处可以拼条件
        lambda.eq(DdProductReview::getIsDelete,0);
        IPage<DdProductReview> pages =  iDdProductReviewService.page(page, lambda);
        return R.ok(pages);
    }


    @ApiOperation(value = "通过id查询")
    @GetMapping("/getById")
    public R<DdProductReview> getById(@RequestParam("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        LambdaQueryWrapper<DdProductReview> wrapper = new QueryWrapper<DdProductReview>()
                            .lambda().eq(DdProductReview::getId,id).eq(DdProductReview::getIsDelete,0);
        return R.ok(iDdProductReviewService.getOne(wrapper));
    }

    @ApiOperation(value = "通过id删除数据")
    @GetMapping("/delete/{id}")
    @Transactional
    public R deleteById(@PathVariable("id") String id){
        if (StringUtils.isBlank(id)) throw new ServiceException("id不能为空");
        //逻辑删除
        LambdaQueryWrapper<DdProductReview> query = new QueryWrapper<DdProductReview>().lambda().eq(DdProductReview::getId, id).eq(DdProductReview::getIsDelete, 0);
        DdProductReview ddProductReview = iDdProductReviewService.getOne(query);
        if(ObjectUtils.isEmpty(ddProductReview)) throw new ServiceException("该数据不存在或者已经被删除");
        ddProductReview.setIsDelete(1);
        iDdProductReviewService.updateById(ddProductReview);
        return R.ok("数据删除成功");
    }


    @ApiOperation(value = "批量删除数据")
    @PostMapping("/deleteByIds")
    @Transactional
    public R deleteByIds(@RequestBody DdProductReviewDto ddProductReviewDto){
        if (CollectionUtils.isEmpty(ddProductReviewDto.getIdList())) throw new ServiceException("要删除的id不能为空!");
        //逻辑删除
        List<DdProductReview> list = new ArrayList<>();
        ddProductReviewDto.getIdList().stream().forEach(id ->{
        DdProductReview ddProductReview = iDdProductReviewService.getById(id);
            if (ObjectUtils.isEmpty(ddProductReview)) throw new ServiceException("id为" + id + "的数据不存在");
            if (1 == ddProductReview.getIsDelete()) throw new ServiceException("id为" + id + "的数据已经被删除");
            ddProductReview.setIsDelete(1);
            list.add(ddProductReview);
        });
        iDdProductReviewService.updateBatchById(list);
        return R.ok("数据删除成功");
    }

    @ApiOperation(value = "新增或者更新数据")
    @PostMapping("/addOrUpdate")
    @Transactional
    public R addOrUpdate(@RequestBody DdProductReviewDto ddProductReviewDto){
        Long id = iDdProductReviewService.addOrUpdate(ddProductReviewDto);
        return R.ok(id);
    }

}
