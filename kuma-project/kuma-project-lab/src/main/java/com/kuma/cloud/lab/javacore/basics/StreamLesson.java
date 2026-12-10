package com.kuma.cloud.lab.javacore.basics;

import java.util.Arrays;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 从集合与数组创建 Stream，练习筛选、转换和汇总。 */
public final class StreamLesson {
    private StreamLesson() {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- Stream：创建流、筛选、转换和汇总 ---");
        List<Integer> scores = List.of(50, 90, 70, 100, 60);

        // stream() 从集合创建流。filter 接收一个返回 boolean 的 Lambda，用来决定保留哪些元素。
        // sorted 排序，map 转换每个元素。到 toList() 这个终结操作时才计算并收集结果。
        List<String> messages = scores.stream()
                .filter(score -> score >= 70)
                .sorted()
                .map(score -> "分数 " + score)
                .toList();
        check("筛选、排序并转换成字符串",
                messages.equals(List.of("分数 70", "分数 90", "分数 100")), messages);

        // 每次终结操作都使用新建的流。mapToInt 把 Integer 转成 int，随后可以直接求和。
        int total = scores.stream()
                .filter(score -> score >= 70)
                .mapToInt(score -> score)
                .sum();
        check("计算达到 70 分的成绩总和", total == 260, total);

        // int[] 可以直接用 Arrays.stream 创建整数流。distinct 去掉重复值，count 返回元素数。
        int[] values = {3, 3, 1, 2, 2};
        long distinctCount = Arrays.stream(values).distinct().count();
        check("数组建流后去重并计数", distinctCount == 3, distinctCount);

        // count 是终结操作。需要第二次遍历时，从原集合重新创建一个 Stream。
        var consumed = scores.stream();
        long count = consumed.count();
        boolean reuseRejected = false;
        try {
            consumed.findFirst();
        } catch (IllegalStateException expected) {
            reuseRejected = true;
        }
        check("已消费的流拒绝第二次终结操作", count == 5 && reuseRejected, reuseRejected);
    }
}
