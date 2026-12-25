package com.ddmc.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ddmc.service.model.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户 Mapper
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
}
