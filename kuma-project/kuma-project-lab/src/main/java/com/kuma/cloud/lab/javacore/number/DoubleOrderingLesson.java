package com.kuma.cloud.lab.javacore.number;

import java.util.List;
import java.util.TreeSet;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 double 运算符、Double.equals() 和集合使用的排序。 */
public final class DoubleOrderingLesson {
    private DoubleOrderingLesson() {}

    public static void main(String[] args) {
        double firstNaN = Double.longBitsToDouble(0x7ff8000000000001L);
        double secondNaN = Double.longBitsToDouble(0x7ff8000000000002L);
        long firstBits = Double.doubleToRawLongBits(firstNaN);
        long secondBits = Double.doubleToRawLongBits(secondNaN);
        check("不同位模式的 NaN 在原始比较中不相等，装箱后相等",
                firstBits != secondBits && firstNaN != secondNaN
                        && Double.valueOf(firstNaN).equals(secondNaN) && Double.compare(firstNaN, secondNaN) == 0,
                List.of(Long.toHexString(firstBits), Long.toHexString(secondBits)));

        double negativeZero = -0.0;
        double positiveZero = 0.0;
        check("原始比较视两个零为相等，Double 将负零排在正零之前",
                negativeZero == positiveZero && !Double.valueOf(negativeZero).equals(positiveZero)
                        && Double.compare(negativeZero, positiveZero) < 0,
                List.of(negativeZero, positiveZero));

        var sorted = new TreeSet<>(List.of(positiveZero, firstNaN, 4.0, secondNaN, negativeZero, Double.POSITIVE_INFINITY));
        check("有序集合保留两个带符号的零，只存一个 NaN 并把它排在最后",
                List.copyOf(sorted).equals(List.of(negativeZero, positiveZero, 4.0, Double.POSITIVE_INFINITY, Double.NaN)),
                sorted);
    }
}
