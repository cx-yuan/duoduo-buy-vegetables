package com.ddmc.service.support;

import java.security.SecureRandom;

/**
 * 提货码生成工具（安全随机，不使用订单ID、手机号等可预测信息）
 *
 * <p>提货码由 8 位大写字母与数字组成（去除易混淆字符 0/O/1/I），
 * 唯一性由 dd_order.uk_order_pickup_code 唯一索引兜底，碰撞时由调用方重试。</p>
 */
public final class PickupCodeSupport {

    /** 去除易混淆字符后的字符集（32 个字符） */
    private static final char[] CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    private static final SecureRandom RANDOM = new SecureRandom();

    private PickupCodeSupport() {
    }

    /**
     * 生成一个提货码（不保证数据库唯一，唯一性由唯一索引及调用方重试保证）
     */
    public static String generate() {
        char[] code = new char[OrderConstants.PICKUP_CODE_LENGTH];
        for (int i = 0; i < code.length; i++) {
            code[i] = CHARS[RANDOM.nextInt(CHARS.length)];
        }
        return new String(code);
    }
}
