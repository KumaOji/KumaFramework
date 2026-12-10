package com.kuma.cloud.lab.javacore.number;

import java.util.List;
import java.util.function.IntSupplier;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较整数溢出回绕、精确检查和在计算前扩大类型。 */
public final class ExactArithmeticLesson {
    private ExactArithmeticLesson() {}

    public static void main(String[] args) {
        int slots = Integer.MAX_VALUE;
        int wrapped = slots + 1;
        check("普通加法会回绕，addExact 在越界时抛异常",
                wrapped == Integer.MIN_VALUE && overflows(() -> Math.addExact(slots, 1))
                        && Math.addExact(slots - 1, 1) == slots, wrapped);

        int batches = 50_000;
        int perBatch = 50_000;
        long widenedAfter = (long) (batches * perBatch);
        long calculatedAsLong = Math.multiplyExact((long) batches, perBatch);
        check("先转成 long 再乘可以保留结果，乘完后再转无法恢复已经回绕的值",
                widenedAfter == -1_794_967_296L && calculatedAsLong == 2_500_000_000L
                        && overflows(() -> Math.multiplyExact(batches, perBatch)),
                List.of(widenedAfter, calculatedAsLong));

        check("toIntExact 允许边界值，拒绝超出 int 范围的正确乘积",
                Math.toIntExact((long) Integer.MAX_VALUE) == Integer.MAX_VALUE
                        && overflows(() -> Math.toIntExact(calculatedAsLong)), calculatedAsLong);
    }

    private static boolean overflows(IntSupplier calculation) {
        try {
            calculation.getAsInt();
            return false;
        } catch (ArithmeticException expected) {
            return true;
        }
    }
}
