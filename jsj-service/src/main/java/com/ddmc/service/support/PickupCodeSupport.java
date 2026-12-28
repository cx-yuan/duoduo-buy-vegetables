package com.ddmc.service.support;

import com.ddmc.common.exception.BusinessException;

import java.security.SecureRandom;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 提货码生成、规范化与脱敏工具（安全随机，不使用订单ID、手机号等可预测信息）
 *
 * <p>提货码由 8 位大写字母与数字组成（去除易混淆字符 0/O/1/I），
 * 唯一性由 dd_order.uk_order_pickup_code 唯一索引兜底，碰撞时由调用方重试。</p>
 * <p>提货码查询/核销时统一去除前后空格并转为大写后严格校验格式；
 * 后台及团长端普通查询只返回脱敏提货码，禁止在日志中输出完整提货码。</p>
 */
public final class PickupCodeSupport {

    /** 去除易混淆字符后的字符集（32 个字符） */
    private static final char[] CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();

    /** 严格提货码格式：8位，字母 A-Z（不含 I/O）+ 数字 2-9 */
    private static final Pattern CODE_PATTERN = Pattern.compile("^[A-HJ-NP-Z2-9]{8}$");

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

    /**
     * 规范化并严格校验用户输入的提货码：去除前后空格、统一大写、校验8位格式
     *
     * @throws BusinessException 提货码为空或格式不正确
     */
    public static String normalizeAndValidate(String rawCode) {
        if (rawCode == null) {
            throw new BusinessException("请输入提货码");
        }
        String normalized = rawCode.trim().toUpperCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new BusinessException("请输入提货码");
        }
        if (!CODE_PATTERN.matcher(normalized).matches()) {
            throw new BusinessException("提货码格式不正确，请输入8位字母数字提货码");
        }
        return normalized;
    }

    /**
     * 提货码脱敏：保留前2位与后2位，中间固定 4 个星号；空值返回 null
     */
    public static String mask(String pickupCode) {
        if (pickupCode == null) {
            return null;
        }
        String code = pickupCode.trim();
        if (code.isEmpty()) {
            return null;
        }
        if (code.length() <= 4) {
            return "****";
        }
        return code.substring(0, 2) + "****" + code.substring(code.length() - 2);
    }
}
