package com.kuma.cloud.lab.javacore.basics;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 Optional 表达查询结果可能缺失，并练习转换和默认值。 */
public final class OptionalLesson {
    private OptionalLesson() {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- Optional：查询结果、转换与默认值 ---");
        Map<Integer, String> names = Map.of(1, " Ada ", 2, " ", 3, "Lin");
        String ada = findName(names, 1).orElse("访客");
        String missing = findName(names, 9).orElse("访客");
        String blank = findName(names, 2).orElse("访客");
        check("姓名去空格，缺失和空白使用默认值",
                ada.equals("Ada") && missing.equals("访客") && blank.equals("访客"), ada + " / " + missing + " / " + blank);

        // orElse 的参数在调用前就求值。orElseGet 只在 Optional 为空时才调用 Supplier。
        StringBuilder fallbackCalls = new StringBuilder();
        Supplier<String> fallback = () -> {
            fallbackCalls.append('次');
            return "访客" + fallbackCalls.length();
        };
        Optional<String> found = findName(names, 1);
        String eager = found.orElse(fallback.get());
        String lazy = found.orElseGet(fallback);
        check("已有姓名时只执行 orElse 的默认值表达式",
                eager.equals("Ada") && lazy.equals("Ada") && fallbackCalls.length() == 1, fallbackCalls.length());

        String generated = findName(names, 9).orElseGet(fallback);
        check("姓名缺失时才调用 orElseGet 的 Supplier",
                generated.equals("访客2") && fallbackCalls.length() == 2, generated);

        // 业务要求姓名必须存在时，使用 orElseThrow 给出原因。直接 get() 无法解释查询失败的业务原因。
        try {
            findName(names, 9).orElseThrow(() -> new IllegalArgumentException("找不到用户 9"));
            throw new IllegalStateException("缺失的姓名必须抛出异常");
        } catch (IllegalArgumentException expected) {
            check("必填结果缺失时抛出有上下文的异常", expected.getMessage().equals("找不到用户 9"),
                    expected.getMessage());
        }

        Map<String, String> courseByLearner = Map.of("Ada", "Spring");
        Function<String, Optional<String>> findCourse = name -> Optional.ofNullable(courseByLearner.get(name));
        // 查教材本身已返回 Optional。map 再包一层，即使 Lin 没有教材，外层仍表示查到了 Lin。
        Optional<Optional<String>> nested = findName(names, 3).map(findCourse);
        check("map 保留内外两层，外层有值而内层为空", nested.equals(Optional.of(Optional.empty())), nested);

        // flatMap 把两次可能为空的查询接成一层。通过一层 Optional 就能选择默认教材。
        Optional<String> course = findName(names, 1).flatMap(findCourse);
        Optional<String> noCourse = findName(names, 3).flatMap(findCourse);
        check("查到姓名和教材时返回 Spring，任一步缺失时得到空结果",
                course.equals(Optional.of("Spring")) && noCourse.isEmpty() && findName(names, 9).flatMap(findCourse).isEmpty(),
                course + " / " + noCourse);
    }

    private static Optional<String> findName(Map<Integer, String> names, int id) {
        // Map 没有该键时返回 null。ofNullable 把 null 变为空 Optional，跳过 map 和 filter。
        return Optional.ofNullable(names.get(id))
                .map(String::strip)
                .filter(name -> !name.isEmpty());
    }
}
