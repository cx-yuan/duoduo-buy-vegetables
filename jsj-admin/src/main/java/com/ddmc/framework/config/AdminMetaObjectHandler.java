package com.ddmc.framework.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * 管理端 MyBatis-Plus 自动填充处理器（createTime / updateTime）
 *
 * <p>jsj-service 中实体时间字段存在 {@link Date} 与 {@link LocalDateTime} 两种类型，
 * 且管理端使用自定义 MybatisSqlSessionFactoryBean，需要显式注册到 GlobalConfig 才会生效。</p>
 */
public class AdminMetaObjectHandler implements MetaObjectHandler {

    @Override
    public void insertFill(MetaObject metaObject) {
        fillIfNull(metaObject, "createTime");
        fillIfNull(metaObject, "updateTime");
    }

    @Override
    public void updateFill(MetaObject metaObject) {
        fill(metaObject, "updateTime");
    }

    private void fillIfNull(MetaObject metaObject, String fieldName) {
        if (metaObject == null || !metaObject.hasSetter(fieldName)) {
            return;
        }
        if (metaObject.getValue(fieldName) != null) {
            return;
        }
        fill(metaObject, fieldName);
    }

    private void fill(MetaObject metaObject, String fieldName) {
        if (metaObject == null || !metaObject.hasSetter(fieldName)) {
            return;
        }
        Class<?> setterType = metaObject.getSetterType(fieldName);
        if (LocalDateTime.class.isAssignableFrom(setterType)) {
            metaObject.setValue(fieldName, LocalDateTime.now());
        } else if (java.sql.Timestamp.class.isAssignableFrom(setterType)) {
            metaObject.setValue(fieldName, new java.sql.Timestamp(System.currentTimeMillis()));
        } else if (Date.class.isAssignableFrom(setterType)) {
            metaObject.setValue(fieldName, new Date());
        }
    }
}
