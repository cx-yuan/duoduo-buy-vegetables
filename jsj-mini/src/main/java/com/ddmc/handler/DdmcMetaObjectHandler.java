package com.ddmc.handler;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Date;

/**
 * 消费者端 MyBatis-Plus 自动填充处理器（createTime / updateTime）
 *
 * <p>实体时间字段存在 Date 与 LocalDateTime 两种类型，按字段实际类型分别填充。</p>
 */
@Component
public class DdmcMetaObjectHandler implements MetaObjectHandler {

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
