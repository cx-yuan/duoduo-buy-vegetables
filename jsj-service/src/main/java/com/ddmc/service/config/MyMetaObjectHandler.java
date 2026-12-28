package com.ddmc.service.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * MyBatis-Plus 自动填充 createTime / updateTime 通用实现
 *
 * <p>实体时间字段存在 Date 与 LocalDateTime 两种类型，按字段类型分别填充。</p>
 * <p>注意：本类不声明为 Spring Bean，避免与 jsj-mini 的 DdmcMetaObjectHandler 冲突；
 * 管理端由 MyBatisConfig 显式注册 AdminMetaObjectHandler，消费者端使用 DdmcMetaObjectHandler。</p>
 */
public class MyMetaObjectHandler implements MetaObjectHandler {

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
