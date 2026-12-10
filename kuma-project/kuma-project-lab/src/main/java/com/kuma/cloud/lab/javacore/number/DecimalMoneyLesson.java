package com.kuma.cloud.lab.javacore.number;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashSet;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用金额练习十进制计算、舍入策略和相等性。 */
public final class DecimalMoneyLesson {
    private DecimalMoneyLesson() {}

    public static void main(String[] args) {
        // 金额从十进制文本构造。new BigDecimal(double) 会保留二进制浮点数的近似值。
        BigDecimal price = new BigDecimal("0.10");
        BigDecimal total = price.multiply(BigDecimal.valueOf(3));
        BigDecimal fromDouble = new BigDecimal(0.1);
        check("三件单价 0.10 的商品合计 0.30，double 构造留下误差",
                total.equals(new BigDecimal("0.30")) && fromDouble.compareTo(price) != 0,
                total + " / " + fromDouble);

        // 1 ÷ 3 没有有限的十进制表示。未指定舍入策略时，divide 会抛异常。
        try {
            BigDecimal.ONE.divide(BigDecimal.valueOf(3));
            throw new IllegalStateException("无精确十进制商时应该抛异常");
        } catch (ArithmeticException expected) {
            check("未指定舍入的除法拒绝无限小数", true, expected.getClass().getSimpleName());
        }
        BigDecimal share = BigDecimal.ONE.divide(BigDecimal.valueOf(3), 2, RoundingMode.DOWN);
        // 前两份各 0.33，最后一份取余下的金额。把三份都取 0.33 会少一分钱。
        BigDecimal remainder = BigDecimal.ONE.subtract(share.add(share));
        check("明确处理舍入余数，分摊结果共计 1 元",
                share.equals(new BigDecimal("0.33")) && remainder.equals(new BigDecimal("0.34"))
                        && share.add(share).add(remainder).compareTo(BigDecimal.ONE) == 0,
                List.of(share, share, remainder));

        // equals 还比较小数位数，HashSet 因此保留两个值。判断金额大小时使用 compareTo。
        BigDecimal displayed = new BigDecimal("0.300");
        int distinct = new HashSet<>(List.of(total, displayed)).size();
        check("0.30 与 0.300 数值相等，但按 equals 去重后有两个元素",
                total.compareTo(displayed) == 0 && !total.equals(displayed) && distinct == 2, distinct);
    }
}
