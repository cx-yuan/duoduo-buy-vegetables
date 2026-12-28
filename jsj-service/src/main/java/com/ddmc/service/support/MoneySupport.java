package com.ddmc.service.support;

import com.ddmc.common.exception.BusinessException;

/**
 * 金额计算统一工具（数据库与 Java 后端统一使用整数「分」存储与计算）
 *
 * <p>业务规范：</p>
 * <ul>
 *     <li>商品售价与参考价上限：999999.99 元（99,999,999 分），前后端校验一致</li>
 *     <li>单价 × 数量、金额合计均使用精确运算并校验溢出，禁止产生错误金额</li>
 *     <li>前端传输与展示统一按字符串分处理，避免 JavaScript Number 精度丢失</li>
 * </ul>
 */
public final class MoneySupport {

    /** 商品售价/参考价上限（分）：999999.99 元 */
    public static final long MAX_PRICE_CENT = 99_999_999L;

    /** 商品售价上限文案（元） */
    public static final String MAX_PRICE_YUAN_TEXT = "999999.99";

    private MoneySupport() {
    }

    /**
     * 价格是否异常（负数或超过业务上限）
     */
    public static boolean isPriceAbnormal(Long priceCent) {
        return priceCent != null && (priceCent < 0 || priceCent > MAX_PRICE_CENT);
    }

    /**
     * 精确乘法：单价（分） × 数量，溢出时抛出业务异常
     */
    public static long multiply(Long priceCent, int quantity) {
        if (priceCent == null) {
            throw new BusinessException("商品价格异常，暂不可结算");
        }
        if (priceCent < 0 || priceCent > MAX_PRICE_CENT) {
            throw new BusinessException("商品价格异常，暂不可结算");
        }
        if (quantity < 0) {
            throw new BusinessException("购买数量不合法");
        }
        try {
            return Math.multiplyExact(priceCent, (long) quantity);
        } catch (ArithmeticException e) {
            throw new BusinessException("商品金额计算异常，暂不可结算");
        }
    }

    /**
     * 精确加法：金额合计（分），溢出时抛出业务异常
     */
    public static long add(long amountCent, long deltaCent) {
        try {
            return Math.addExact(amountCent, deltaCent);
        } catch (ArithmeticException e) {
            throw new BusinessException("金额合计计算异常，暂不可结算");
        }
    }
}
