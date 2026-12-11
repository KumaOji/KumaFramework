package com.kuma.cloud.lab.javacore.basics;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/**
 * 包装类对应关系为 byte → Byte、short → Short、int → Integer、long → Long、
 * float → Float、double → Double、char → Character、boolean → Boolean。
 */
public final class WrapperLesson {
    private WrapperLesson() {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 包装类：自动装箱、拆箱、值比较和 null ---");

        // int 赋给 Integer 时自动装箱，Integer 赋给 int 时自动拆箱。
        Integer boxed = 42;
        int unboxed = boxed;
        check("自动装箱和拆箱保留数值", unboxed == 42, unboxed);

        // valueOf 返回包装对象，intValue 显式取出 int。比较两个包装对象的值可以用 equals。
        Integer first = Integer.valueOf("1000");
        Integer second = Integer.valueOf(1000);
        check("显式创建包装值并用 equals 比较",
                first.equals(second) && first.intValue() == 1000, first);

        // 泛型参数用引用类型。List<Integer> 存放包装对象，算术运算会先拆箱。
        List<Integer> scores = List.of(20, 22);
        int total = scores.get(0) + scores.get(1);
        check("加法前自动拆箱", total == 42, total);

        // 包装类型可以保存 null。需要 int 时先处理缺失值，再拆箱。
        Integer missing = null;
        int fallback = missing == null ? 0 : missing;
        check("为空值提供默认值", fallback == 0, fallback);

        try {
            int invalid = missing;
            throw new IllegalStateException("预期 null 拆箱失败，实际得到 " + invalid);
        } catch (NullPointerException expected) {
            check("直接拆箱 null 会抛出 NullPointerException", true, expected.getClass().getSimpleName());
        }

        boolean useDefault = false;
        Integer kept = useDefault ? Integer.valueOf(0) : missing;
        check("条件表达式的两支都是 Integer 时，选中的缺失值保持为 null", kept == null, kept);
        try {
            Integer invalid = useDefault ? 0 : missing;
            throw new AssertionError("混用 int 和 Integer 的条件表达式应拆箱，实际得到 " + invalid);
        } catch (NullPointerException expected) {
            check("一支改为 int 后，赋给 Integer 之前也会先拆箱", true, expected.getClass().getSimpleName());
        }
    }
}
