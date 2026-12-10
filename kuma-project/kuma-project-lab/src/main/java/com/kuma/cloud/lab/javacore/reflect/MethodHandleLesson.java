package com.kuma.cloud.lab.javacore.reflect;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.WrongMethodTypeException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习带类型的方法句柄、绑定接收者和精确调用。 */
public final class MethodHandleLesson {
    private MethodHandleLesson() {}

    public static void main(String[] args) throws Throwable {
        MethodType parameters = MethodType.methodType(String.class, int.class, int.class);
        var substring = MethodHandles.publicLookup().findVirtual(String.class, "substring", parameters);
        // 查找方法时只列显式参数。句柄执行实例方法时还需要接收者，所以类型中有三个参数。
        String value = (String) substring.invokeExact("Java", 1, 3);
        check("类型中第一个参数为接收者，精确调用得到 av",
                substring.type().equals(MethodType.methodType(String.class, String.class, int.class, int.class))
                        && value.equals("av"), substring.type() + " / " + value);

        var bound = substring.bindTo("Spring");
        // bindTo 固定接收者。精确调用不允许把 Integer 参数当成 int，即使实际数值为 1。
        Integer start = 1;
        try {
            String unexpected = (String) bound.invokeExact(start, 4);
            throw new IllegalStateException("预期精确调用拒绝 Integer 实参，实际得到 " + unexpected);
        } catch (WrongMethodTypeException expected) {
            check("装箱参数与精确签名不匹配", bound.type().equals(parameters), expected.getClass().getSimpleName());
        }

        // invoke 可以进行这里所需的拆箱和返回值适配。invokeExact 则必须让调用点签名完全相同。
        CharSequence converted = (CharSequence) bound.invoke(start, 4);
        String exact = (String) bound.invokeExact(1, 4);
        check("适配调用和精确调用都取出 pri", exact.equals("pri") && exact.contentEquals(converted),
                converted + " / " + exact);
    }
}
