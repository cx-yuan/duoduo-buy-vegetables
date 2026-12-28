package com.ddmc.service.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.ddmc.service.dto.consumer.ConsumerListQuery;
import com.ddmc.service.dto.consumer.ConsumerListVo;
import com.ddmc.service.model.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户 Mapper
 *
 * <p>自定义 SQL 见 resources/mapper/user/UserMapper.xml</p>
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {

    /**
     * 加行锁读取移动端用户（SELECT ... FOR UPDATE）。
     * 登录签发Token与账号启停统一先锁用户行，避免停用过程中再次签发有效Token。
     */
    User lockById(@Param("userId") Long userId);

    /**
     * 统计有效后台账号（sys_user，管理员/团长等）引用某头像路径的数量（用于消费者旧头像清理前的引用校验）
     */
    int countAdminUsersByAvatar(@Param("avatar") String avatar);

    /**
     * 消费者列表查询（左关联敏感信息表取手机号，单条 SQL 避免 N+1），分页由 PageHelper 在管理端控制
     */
    List<ConsumerListVo> selectConsumerList(@Param("query") ConsumerListQuery query);
}
