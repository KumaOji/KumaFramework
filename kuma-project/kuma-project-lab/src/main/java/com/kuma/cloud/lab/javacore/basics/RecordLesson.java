package com.kuma.cloud.lab.javacore.basics;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习 record 的组件、值比较、紧凑构造器和防御性复制。 */
public final class RecordLesson {
    private RecordLesson() {}

    // 括号里声明 record 组件。编译器生成构造器、同名访问器、equals、hashCode 和 toString。
    private record Student(String name, int age) {}

    private record StudyPlan(String title, List<String> topics) {
        // 紧凑构造器省略参数列表，直接使用组件名校验或调整参数。
        private StudyPlan {
            if (title == null || title.isBlank()) {
                throw new IllegalArgumentException("学习计划标题不能为空");
            }
            // 构造器方法体结束后，编译器把处理过的参数写入对应的 final 字段。
            title = title.strip();
            // List.copyOf 为列表创建不可修改的快照，元素仍使用原来的引用。本例元素是不可变的 String。
            topics = List.copyOf(topics);
        }
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- record：组件、值比较、紧凑构造器与防御性复制 ---");

        Student first = new Student("Ada", 18);
        // 访问器的名字就是组件名。把 first 作为 evidence 打印时会调用生成的 toString()。
        check("通过 name() 和 age() 读取组件", first.name().equals("Ada") && first.age() == 18, first);

        Student sameValues = new Student("Ada", 18);
        Student differentAge = new Student("Ada", 19);
        // == 比较两个引用。生成的 equals 比较同一 record 类型的组件值。
        check("组件值相同的两个 record 相等，hashCode 相同",
                first != sameValues && first.equals(sameValues) && first.hashCode() == sameValues.hashCode(), sameValues);
        check("一个组件不同就不相等", !first.equals(differentAge), differentAge);

        List<String> source = new ArrayList<>(List.of("record"));
        StudyPlan plan = new StudyPlan("  Java 基础  ", source);
        // record 的 final 字段固定的是列表引用。构造时复制列表，外部追加元素就不会影响计划。
        source.add("Stream");
        check("构造时去掉标题两端空白，并保存列表快照",
                plan.title().equals("Java 基础") && plan.topics().equals(List.of("record")), plan);

        try {
            plan.topics().add("集合");
            throw new IllegalStateException("预期计划列表不可修改");
        } catch (UnsupportedOperationException expected) {
            check("访问器返回的列表也不可修改", plan.topics().equals(List.of("record")), plan.topics());
        }

        try {
            new StudyPlan("  ", List.of("record"));
            throw new IllegalStateException("预期构造器拒绝空白标题");
        } catch (IllegalArgumentException expected) {
            check("紧凑构造器拒绝空白标题", true, expected.getMessage());
        }
    }
}
