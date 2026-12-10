package com.kuma.cloud.lab.javacore.basics;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习函数式接口、Lambda 的参数和方法引用。 */
public final class LambdaLesson {
    private LambdaLesson() {}

    // 函数式接口提供一个抽象方法，Lambda 的入参和返回值要与它匹配。
    @FunctionalInterface
    private interface ScoringRule {
        int apply(int score);
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- Lambda：函数式接口、局部变量捕获和方法引用 ---");
        int bonus = 5;
        // 参数类型来自 ScoringRule。Lambda 可读取保持不再赋值的局部变量 bonus。
        ScoringRule addBonus = score -> score + bonus;
        // bonus++ 会导致上一行无法编译。需要新的加分值时，可以声明另一个变量。
        ScoringRule doubleScore = score -> {
            int result = score * 2;
            return result;
        };
        check("表达式和代码块两种 Lambda 写法",
                addBonus.apply(70) == 75 && doubleScore.apply(30) == 60, addBonus.apply(70));

        // 类名::静态方法，相当于 text -> Integer.valueOf(text)。
        Function<String, Integer> parse = Integer::valueOf;
        // 类名::实例方法，参数充当接收者，相当于 text -> text.strip()。
        Function<String, String> strip = String::strip;
        int number = parse.apply(strip.apply(" 42 "));
        check("静态方法引用和未绑定的实例方法引用", number == 42, number);

        // 对象::实例方法，接收者在创建引用时已确定。
        Predicate<String> startsWith = "Java 基础"::startsWith;
        // 类名::new，把创建对象这一步交给 Supplier。每次 get() 会创建一个列表。
        Supplier<List<String>> newList = ArrayList::new;
        List<String> matches = newList.get();
        if (startsWith.test("Java")) {
            matches.add("Java");
        }
        check("已绑定的方法引用与构造器引用", matches.equals(List.of("Java")) && newList.get().isEmpty(), matches);
    }
}
