package com.ddmc.service.util;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;

import java.io.IOException;
import java.math.BigInteger;

/**
 * 严格整数反序列化器（字段级局部校验，不修改全局 Jackson 配置）。
 *
 * <p>仅接受 JSON 整数 token，拒绝小数、字符串、布尔、对象、数组等非法类型，
 * 避免默认的 ACCEPT_FLOAT_AS_INT 将 4.5、1.0 之类的小数静默截断为整数后通过业务校验；
 * 超出 int 范围的整数同样拒绝。null 交由业务层统一判空并提示。</p>
 */
public class StrictIntegerDeserializer extends JsonDeserializer<Integer> {

    private static final BigInteger INT_MIN = BigInteger.valueOf(Integer.MIN_VALUE);
    private static final BigInteger INT_MAX = BigInteger.valueOf(Integer.MAX_VALUE);

    @Override
    public Integer deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        JsonToken token = p.currentToken();
        if (token == JsonToken.VALUE_NULL) {
            return null;
        }
        // 仅接受 JSON 整数字面量；小数（4.5 / 4.0 / 4e0）、字符串（"4"）、布尔等一律拒绝
        if (token != JsonToken.VALUE_NUMBER_INT) {
            return (Integer) ctxt.handleUnexpectedToken(Integer.class, p);
        }
        BigInteger value = p.getBigIntegerValue();
        if (value.compareTo(INT_MIN) < 0 || value.compareTo(INT_MAX) > 0) {
            return (Integer) ctxt.handleWeirdNumberValue(Integer.class, value, "数值超出整数范围");
        }
        return value.intValue();
    }
}
