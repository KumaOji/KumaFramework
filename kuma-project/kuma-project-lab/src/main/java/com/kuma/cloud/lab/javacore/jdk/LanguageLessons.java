package com.kuma.cloud.lab.javacore.jdk;

import java.util.List;

/** 观察 switch 表达式、文本块、record、类型模式和密封类型。 */
final class LanguageLessons {
    private LanguageLessons() { }

    static void jdk14() {
        String day = "MON";
        // switch 表达式产生一个值。箭头右边是代码块时，用 yield 交出分支的结果。
        int hours = switch (day) {
            case "SAT", "SUN" -> 0;
            default -> { int standard = 8; yield standard; }
        };
        JdkVersionLearningDemo.check(hours == 8, "switch expression/yield 错误");
        System.out.println("switch 表达式：箭头分支、多个标签、yield 通过。");
    }

    static void jdk15() {
        // 两行在源码中的共同缩进会去除，beta 前额外的两个空格会保留。
        // 结束引号单独放在下一行，结果保留 beta 后的换行符。
        String block = """
                alpha
                  beta
                """;
        JdkVersionLearningDemo.check(block.equals("alpha\n  beta\n"), "文本块缩进或末尾换行错误");
        System.out.println("Text blocks：公共缩进移除与末尾换行检查通过。");
    }

    record User(String name, int age) {
        // 紧凑构造器可以先校验组件，成功退出后由编译器完成字段赋值。
        User {
            if (name == null || name.isBlank() || age < 0) throw new IllegalArgumentException("invalid user");
        }
    }

    static void jdk16() {
        Object value = new User("Kuma", 25);
        // 类型匹配成功后，&& 右侧就能直接使用绑定好的 User 变量。
        JdkVersionLearningDemo.check(value instanceof User user && user.age() == 25, "instanceof 模式匹配错误");
        JdkVersionLearningDemo.check(value.equals(new User("Kuma", 25)), "record 值相等错误");
        JdkVersionLearningDemo.expect(IllegalArgumentException.class, () -> new User("Kuma", -1));
        // Stream.toList() 的结果是不可修改的列表，add 会抛出异常。
        List<String> list = java.util.stream.Stream.of("a", "b").toList();
        JdkVersionLearningDemo.expect(UnsupportedOperationException.class, () -> list.add("c"));
        System.out.println("record 访问器/equals/紧凑构造器、instanceof 模式匹配、Stream.toList 不可修改通过。");
    }

    // permits 限定直接实现者。这两个 record 作为 final 类型满足密封接口的要求。
    sealed interface Shape permits Circle, Rectangle { }
    record Circle(double radius) implements Shape { }
    record Rectangle(double width, double height) implements Shape { }

    static void jdk17() {
        JdkVersionLearningDemo.check(Shape.class.isSealed(), "sealed 元数据错误");
        JdkVersionLearningDemo.check(Shape.class.getPermittedSubclasses().length == 2, "允许子类数量错误");
        System.out.println("sealed：继承边界与 permitted subclasses 元数据检查通过；穷举模式 switch 见 JDK 21。");
    }
}
