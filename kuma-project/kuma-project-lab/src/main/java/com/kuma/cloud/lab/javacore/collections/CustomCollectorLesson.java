package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collector;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 Collector.of 汇总已发布课程，验证合并及结果快照。 */
public final class CustomCollectorLesson {
    private CustomCollectorLesson() {}

    private record Lesson(String title, int minutes, boolean published) {}

    private record Summary(List<String> titles, int totalMinutes) {}

    private static final class Accumulator {
        private final List<String> titles = new ArrayList<>();
        private int totalMinutes;

        void add(Lesson lesson) {
            if (lesson.published()) {
                titles.add(lesson.title());
                totalMinutes += lesson.minutes();
            }
        }

        Accumulator merge(Accumulator later) {
            // 保留流的遇见顺序，空分区合并时不增加标题或时长。
            titles.addAll(later.titles);
            totalMinutes += later.totalMinutes;
            return this;
        }

        Summary snapshot() {
            return new Summary(List.copyOf(titles), totalMinutes);
        }
    }

    public static void main(String[] args) {
        Collector<Lesson, Accumulator, Summary> collector = Collector.of(
                Accumulator::new, Accumulator::add, Accumulator::merge, Accumulator::snapshot);
        List<Lesson> lessons = List.of(new Lesson("Java", 20, true), new Lesson("草稿", 90, false),
                new Lesson("Spring", 30, true), new Lesson("JDBC", 15, true));
        var expected = new Summary(List.of("Java", "Spring", "JDBC"), 65);
        var sequential = lessons.stream().collect(collector);
        var parallel = lessons.parallelStream().collect(collector);
        check("顺序和并行收集都有相同的标题顺序和总时长",
                sequential.equals(expected) && parallel.equals(expected), List.of(sequential, parallel));

        var empty = List.of(new Lesson("草稿", 90, false)).stream().collect(collector);
        check("所有项目都被跳过时，标题为空且总时长为零",
                empty.equals(new Summary(List.of(), 0)), empty);

        // 直接调用 collector 的组成操作，观察分区合并和完成器产生的独立快照。
        var left = collector.supplier().get();
        var right = collector.supplier().get();
        collector.accumulator().accept(left, lessons.getFirst());
        collector.accumulator().accept(right, lessons.getLast());
        var merged = collector.combiner().apply(left, right);
        var snapshot = collector.finisher().apply(merged);
        collector.accumulator().accept(merged, new Lesson("AOP", 10, true));
        check("完成器冻结已合并结果，之后修改累加容器不会改变旧结果",
                snapshot.equals(new Summary(List.of("Java", "JDBC"), 35))
                        && collector.finisher().apply(merged).equals(new Summary(List.of("Java", "JDBC", "AOP"), 45)),
                snapshot);
    }
}
