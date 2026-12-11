package com.kuma.cloud.lab.javacore.number;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照逐项和汇总舍入，以及精确转换到整数分的边界。 */
public final class DecimalRoundingBoundaryLesson {
    private DecimalRoundingBoundaryLesson() {}

    public static void main(String[] args) {
        BigDecimal fee = new BigDecimal("0.05").multiply(new BigDecimal("0.10"));
        BigDecimal exactTotal = fee.multiply(BigDecimal.valueOf(3));
        BigDecimal eachThenSum = fee.setScale(2, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(3));
        BigDecimal sumThenRound = exactTotal.setScale(2, RoundingMode.HALF_UP);
        check("三项费用各为 0.005，逐项舍入合计 0.03，汇总后舍入为 0.02",
                fee.compareTo(new BigDecimal("0.005")) == 0 && eachThenSum.equals(new BigDecimal("0.03"))
                        && sumThenRound.equals(new BigDecimal("0.02")), List.of(fee, eachThenSum, sumThenRound));

        BigDecimal even = fee.setScale(2, RoundingMode.HALF_EVEN);
        BigDecimal nextEven = exactTotal.setScale(2, RoundingMode.HALF_EVEN);
        check("HALF_EVEN 在中点选末位为偶数的结果，0.005 得到 0.00，0.015 得到 0.02",
                even.equals(new BigDecimal("0.00")) && nextEven.equals(new BigDecimal("0.02")), List.of(even, nextEven));

        // 先移动小数点再精确转换。允许无损去掉尾随零，拒绝丢掉实际分以下的数值。
        long cents = new BigDecimal("12.340").movePointRight(2).longValueExact();
        try {
            fee.movePointRight(2).longValueExact();
            throw new IllegalStateException("半分钱不能精确转为整数分");
        } catch (ArithmeticException expected) {
            check("12.340 能精确转换成 1234 分，0.005 元不能直接转换", cents == 1234, cents);
        }
    }
}
