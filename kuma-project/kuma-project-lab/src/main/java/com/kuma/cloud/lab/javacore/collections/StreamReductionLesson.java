package com.kuma.cloud.lab.javacore.collections;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较顺序和并行归约，观察初始值和合并函数的约束。 */
public final class StreamReductionLesson {
    private StreamReductionLesson() {}

    private record Totals(int count, int pages) {
        Totals addPageCount(int pageCount) {
            return new Totals(count + 1, pages + pageCount);
        }

        Totals combine(Totals other) {
            return new Totals(count + other.count, pages + other.pages);
        }
    }

    public static void main(String[] args) {
        List<Integer> pages = List.of(20, 30, 15, 35);
        Totals empty = new Totals(0, 0);
        // 三参数 reduce 的累加器接收单个元素，合并器接收一组已经完成的局部统计。
        // 每次都返回新记录，分区之间可以复用初始值而不共享可变计数器。
        Totals sequential = pages.stream().reduce(empty, Totals::addPageCount, Totals::combine);
        Totals parallel = pages.parallelStream().reduce(empty, Totals::addPageCount, Totals::combine);
        check("顺序和并行都统计到 4 册、100 页",
                sequential.equals(new Totals(4, 100)) && parallel.equals(sequential), parallel);

        // 分区个数由流决定。这里用固定两个分区说明为什么不能把一笔固定加分当作初始值传入。
        int bonus = 10;
        int onePartition = pages.stream().reduce(bonus, Integer::sum);
        int left = pages.subList(0, 2).stream().reduce(bonus, Integer::sum);
        int right = pages.subList(2, 4).stream().reduce(bonus, Integer::sum);
        check("把 10 当初始值时，一个分区得到 110，两个分区合并为 120",
                onePartition == 110 && left + right == 120, List.of(onePartition, left + right));

        // 加法的单位元为 0。先求各分区的和，最后在总数上只加一次固定值。
        int totalWithBonus = pages.parallelStream().reduce(0, Integer::sum) + bonus;
        check("用单位元归约后只加一次额外页数", totalWithBonus == 110, totalWithBonus);
    }
}
