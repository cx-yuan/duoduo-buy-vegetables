package com.ddmc.service.service.impl;


import com.ddmc.service.model.DdProductFavorite;
import com.ddmc.service.mapper.DdProductFavoriteMapper;
import com.ddmc.service.service.IDdProductFavoriteService;
import com.ddmc.service.dto.DdProductFavoriteDto;

import com.ddmc.common.exception.BusinessException;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;


/**
 * 商品收藏表 Service 实现（jsj-service）
 *
 * @author 
 * @since 2026-12-25
 */
@Service
@Slf4j
public class DdProductFavoriteServiceImpl extends ServiceImpl<DdProductFavoriteMapper, DdProductFavorite> implements IDdProductFavoriteService {

    @Override
    public Long addOrUpdate(DdProductFavoriteDto ddProductFavoriteDto) {
        if (ddProductFavoriteDto == null) {
            throw new BusinessException("数据不能为空");
        }
        DdProductFavorite ddProductFavorite = new DdProductFavorite();
        BeanUtils.copyProperties(ddProductFavoriteDto, ddProductFavorite);
        if (ddProductFavoriteDto.getId() == null) {
            save(ddProductFavorite);
        } else {
            updateById(ddProductFavorite);
        }
        return ddProductFavorite.getId();
    }
}
