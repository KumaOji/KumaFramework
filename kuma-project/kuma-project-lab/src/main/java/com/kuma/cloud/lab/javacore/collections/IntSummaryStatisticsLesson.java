package com.kuma.cloud.lab.javacore.collections;

import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.OptionalInt;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照缺失值、真实的零值以及分批统计的合并。 */
public final class IntSummaryStatisticsLesson {
    private IntSummaryStatisticsLesson() {}

    public static void main(String[] args) {
        var morning = summarize(List.of(OptionalInt.empty(), OptionalInt.of(0), OptionalInt.of(8)));
        var afternoon = summarize(List.of(OptionalInt.of(4), OptionalInt.empty(), OptionalInt.of(12), OptionalInt.of(16)));
        check("缺失值不计入统计，真实的零值仍参与计数和最小值",
                morning.getCount() == 2 && morning.getSum() == 8 && morning.getMin() == 0,
                morning);

        // combine 合并计数、总和和范围，平均值由合并后的计数与总和计算。
        double averageOfAverages = (morning.getAverage() + afternoon.getAverage()) / 2;
        morning.combine(afternoon);
        check("合并后按 5 项总分计算平均分 8，直接平均两批均值会得到别的结果",
                morning.getCount() == 5 && morning.getSum() == 40 && morning.getAverage() == 8.0
                        && morning.getAverage() != averageOfAverages
                        && morning.getMin() == 0 && morning.getMax() == 16, List.of(morning, averageOfAverages));

        var missing = summarize(List.of(OptionalInt.empty(), OptionalInt.empty()));
        check("没有有效分数时，计数为零，最小和最大值仍为初始值",
                missing.getCount() == 0 && missing.getSum() == 0 && missing.getAverage() == 0.0
                        && missing.getMin() == Integer.MAX_VALUE && missing.getMax() == Integer.MIN_VALUE,
                missing);

        morning.combine(missing);
        check("合并没有有效分数的批次后，计数、平均值和范围保持原样",
                morning.getCount() == 5 && morning.getAverage() == 8.0 && morning.getMin() == 0
                        && morning.getMax() == 16, morning);
    }

    private static IntSummaryStatistics summarize(List<OptionalInt> scores) {
        return scores.stream().flatMapToInt(OptionalInt::stream).summaryStatistics();
    }
}
