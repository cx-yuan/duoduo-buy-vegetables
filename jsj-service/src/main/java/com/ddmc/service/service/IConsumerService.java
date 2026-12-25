package com.ddmc.service.service;

import com.ddmc.service.dto.consumer.ConsumerDetailVo;
import com.ddmc.service.dto.consumer.ConsumerListQuery;
import com.ddmc.service.dto.consumer.ConsumerListVo;
import com.ddmc.service.dto.consumer.ConsumerStatusCommand;

import java.util.List;

/**
 * 消费者管理服务（复用移动端 user / user_sensitive_info / user_login_session 体系）
 */
public interface IConsumerService {

    /**
     * 查询消费者列表（手机号脱敏返回；仅执行列表SQL，分页由调用方控制）
     */
    List<ConsumerListVo> selectConsumerList(ConsumerListQuery query);

    /**
     * 查询消费者详情（只读，手机号脱敏，不返回Token/OpenID/UnionID等认证信息）
     */
    ConsumerDetailVo selectConsumerDetail(Long userId);

    /**
     * 启用/停用消费者账号（停用时同步失效已有登录会话与Token缓存）
     */
    boolean changeStatus(ConsumerStatusCommand command);
}
