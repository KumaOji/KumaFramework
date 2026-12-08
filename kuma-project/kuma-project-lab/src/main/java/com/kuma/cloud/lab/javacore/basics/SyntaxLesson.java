package com.kuma.cloud.lab.javacore.basics;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 从表达式求值到资源关闭，每个检查对应一个独立的语法现象。 */
final class SyntaxLesson {
    static void run() {
        System.out.println("--- Java 语法：数值、控制流、字符串、泛型、集合、异常、Stream ---");
        int value = 5;
        // 从左到右计算。value++ 取 5 后加到 6，++value 先加到 7 再取 7。
        int expression = value++ + ++value;
        check("前置/后置自增", expression == 12 && value == 7, expression + "/" + value);
        // 两个 int 相除向零截断。有 double 参与时，按浮点除法计算。
        check("整数除法/浮点除法", 5 / 2 == 2 && 5 / 2.0 == 2.5, "2 / 2.5");
        // 转成 byte 只保留低 8 位，按有符号值解释为 -126。int 加法溢出后回绕。
        check("窄化转换与溢出", (byte) 130 == -126 && Integer.MAX_VALUE + 1 == Integer.MIN_VALUE, (byte) 130);
        // -1 的 32 位都是 1。>>> 从左补 0，>> 从左补符号位 1。
        check("移位", (-1 >>> 1) == Integer.MAX_VALUE && (-1 >> 1) == -1, -1 >>> 1);
        int[] calls = {0};
        // 左边为 false 时，&& 跳过右侧，布尔 & 仍会执行右侧的自增。
        boolean ignored = false && ++calls[0] > 0;
        boolean evaluated = false & ++calls[0] > 0;
        check("短路求值", !ignored && !evaluated && calls[0] == 1, calls[0]);
        int sum = 0;
        for (int i = 0; i < 6; i++) {
            // continue 跳过 i=2 这一轮，break 在 i=5 时退出循环。
            if (i == 2) continue;
            if (i == 5) break;
            sum += i;
        }
        // 实际累加了 0、1、3、4，switch 表达式把匹配分支的值 80 赋给 selected。
        int selected = switch (sum) { case 8 -> 80; default -> -1; };
        check("for/continue/break/switch", selected == 80, selected);
        // 字面量使用字符串池，new 创建另一个 String。equals 比内容，intern 返回池中的引用。
        String literal = "kuma";
        String allocated = new String(literal);
        check("String ==/equals/intern", literal != allocated && literal.equals(allocated)
                && literal == allocated.intern(), "引用不同、内容相等、intern相同");
        // 把 int 赋给 Integer 时自动装箱。intValue() 显式取出基本类型值。
        Integer boxed = 42;
        check("装箱/拆箱", boxed.intValue() == 42, boxed);
        Integer absent = null;
        try {
            // 赋给 int 时自动拆箱，null 无法提供 int 值，所以抛出 NullPointerException。
            int invalid = absent;
            throw new IllegalStateException("Unexpected unboxing: " + invalid);
        } catch (NullPointerException expected) {
            System.out.println("null 拆箱 -> NullPointerException (expected)");
        }
        // 用 ArrayList 包装初始元素，接下来可以向原列表添加元素。
        List<Integer> mutable = new ArrayList<>(List.of(1, 2, 3));
        List<? extends Number> producer = mutable;
        List<Number> consumer = new ArrayList<>();
        copy(producer, consumer);
        // 创建不可修改的列表快照。之后向 mutable 添加 4 时，快照保留原来的三个元素。
        List<Integer> snapshot = List.copyOf(mutable);
        mutable.add(4);
        check("泛型 extends/super 与集合快照", consumer.size() == 3 && snapshot.size() == 3, consumer);
        // 保留偶数 2 和 4，收集成 Map，键是原值，值是平方。
        Map<Integer, Integer> squares = mutable.stream().filter(n -> n % 2 == 0)
                .collect(Collectors.toMap(n -> n, n -> n * n));
        check("Lambda/Stream/filter/collect", squares.equals(Map.of(2, 4, 4, 16)), squares);
        List<String> events = new ArrayList<>();
        // 退出时先关闭 second，再关闭 first。两次 close 的异常附在代码块抛出的主异常上。
        try (Resource first = new Resource("first", events); Resource second = new Resource("second", events)) {
            throw new IllegalArgumentException("body");
        } catch (IllegalArgumentException expected) {
            check("try-with-resources 逆序关闭与 suppressed", events.equals(List.of("second", "first"))
                    && expected.getSuppressed().length == 2, events);
        }
    }

    private static void copy(List<? extends Number> source, List<? super Number> target) {
        // source 允许读出 Number，target 允许写入 Number，所以可以直接用 addAll。
        target.addAll(source);
    }

    private record Resource(String name, List<String> events) implements AutoCloseable {
        // 先记录关闭顺序，再故意抛出异常，让调用方观察 suppressed 异常。
        @Override public void close() { events.add(name); throw new IllegalStateException(name); }
    }
}
