package com.kuma.cloud.lab.javacore.basics;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习泛型类、泛型方法、类型上界和通配符。 */
public final class GenericsLesson {
    private GenericsLesson() {}

    // T 是类型参数。使用 Box 时指定 T，构造器和 get() 就使用相应的类型。
    private static final class Box<T> {
        private final T value;

        Box(T value) {
            this.value = value;
        }

        T get() {
            return value;
        }
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 泛型：类型参数、泛型方法、extends 和 super ---");
        Box<String> text = new Box<>("Java");
        Box<Integer> number = new Box<>(42);
        // Box<int> 无法编译，因为泛型参数要求引用类型。用 Integer 可以让 42 自动装箱。
        // 右侧 <> 由编译器推断。访问器分别返回 String 和 Integer。
        String name = text.get();
        Integer answer = number.get();
        check("同一个泛型类可以使用不同的类型", name.equals("Java") && answer.equals(42), name + " / " + answer);

        // 编译器从实参推断每次调用的 T。firstNumber 把可用的 T 限定为 Number 及其子类型。
        String firstName = first(List.of("Ada", "Lin"));
        Integer firstScore = firstNumber(List.of(80, 90));
        check("泛型方法保留调用时的具体类型",
                firstName.equals("Ada") && firstScore.equals(80), firstName + " / " + firstScore);

        List<Object> target = new ArrayList<>();
        copyNumbers(List.of(1, 2), target);
        copyNumbers(List.of(2.5), target);
        check("从不同的数值列表读取，再写入上层类型的列表",
                target.equals(List.of(1, 2, 2.5)), target);
    }

    // 方法自己的类型参数写在返回类型之前。同一个 T 同时约束列表元素和返回值。
    private static <T> T first(List<T> items) {
        return items.getFirst();
    }

    private static <T extends Number> T firstNumber(List<T> items) {
        return first(items);
    }

    static void copyNumbers(List<? extends Number> source, List<? super Number> target) {
        // source 可以读出 Number。target 接受 Number，例如 List<Number> 或 List<Object>。
        // source.add(42) 无法编译，source 也可能是只接受 Double 的 List<Double>。
        target.addAll(source);
    }
}
