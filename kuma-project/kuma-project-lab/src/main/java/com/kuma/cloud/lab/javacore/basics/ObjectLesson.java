package com.kuma.cloud.lab.javacore.basics;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 通过几组对象对照，观察引用、动态分派、相等性和浅拷贝。 */
public final class ObjectLesson {
    private static class Parent {
        String name = "parent-field";
        String describe() { return "parent-method"; }
    }
    private static final class Child extends Parent {
        // 子类声明同名字段会隐藏父类字段。同一个 Child 对象里仍有两个 name 字段。
        String name = "child-field";
        // 实例方法可以重写，调用时按运行时对象的类型分派。
        @Override String describe() { return "child-method"; }
    }
    private static final class Box { int value = 1; }
    // record 自动生成访问器、equals 和 hashCode。tags 保存的是一个列表引用。
    private record Person(String name, List<String> tags) {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 对象：引用、值传递、多态、equals/hashCode、浅拷贝 ---");
        // original 持有一个 Box 的引用。传参时复制这个引用，两个变量一开始指向同一个 Box。
        Box original = new Box();
        mutateAndReassign(original);
        check("Java 值传递：引用副本可改对象、重新赋值不改调用方", original.value == 2, original.value);
        // 声明类型是 Parent，运行时对象是 Child。字段读到 Parent 的值，方法执行 Child 的实现。
        Parent polymorphic = new Child();
        check("字段隐藏与方法动态分派", polymorphic.name.equals("parent-field")
                && polymorphic.describe().equals("child-method"), polymorphic.name + "/" + polymorphic.describe());
        // 分别创建两个 Person 和两个列表。对象身份各自独立，成员内容相等。
        Person first = new Person("Kuma", new ArrayList<>(List.of("java")));
        Person equal = new Person("Kuma", new ArrayList<>(List.of("java")));
        check("record 的内容相等与 hashCode 契约", first != equal && first.equals(equal)
                && first.hashCode() == equal.hashCode(), first);
        // HashSet 根据 hashCode 定位，再用 equals 判断同一位置上的候选元素是否相等。
        check("HashSet 按 equals/hashCode 去重", new HashSet<>(List.of(first, equal)).size() == 1, "size=1");
        // shallow 与 first 共享同一个列表，copied 持有当时元素的不可修改快照。
        Person shallow = new Person(first.name(), first.tags());
        Person copied = new Person(first.name(), List.copyOf(first.tags()));
        // record 固定了 tags 引用，引用指向的 ArrayList 仍允许添加元素。
        first.tags().add("jvm");
        check("record 仅浅不可变；共享成员与集合副本", shallow.tags().size() == 2 && copied.tags().size() == 1,
                "shared=" + shallow.tags() + ", copied=" + copied.tags());
        System.out.println("参与 hashCode 的可变成员变化后，不应继续把该对象作为哈希集合键使用。");
    }

    private static void mutateAndReassign(Box box) {
        // 通过引用副本修改共享对象，调用方看到 value 变为 2。
        box.value = 2;
        // 以后两行只影响形参及新建的 Box，original 仍指向原来的对象。
        box = new Box();
        box.value = 99;
    }
}
