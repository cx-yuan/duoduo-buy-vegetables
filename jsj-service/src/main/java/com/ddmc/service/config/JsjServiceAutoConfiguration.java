package com.ddmc.service.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.autoconfigure.AutoConfiguration;

/**
 * jsj-service 自动配置：Mapper 扫描。
 */
@AutoConfiguration
@MapperScan("com.ddmc.service.mapper")
public class JsjServiceAutoConfiguration {
}
