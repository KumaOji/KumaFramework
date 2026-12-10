package com.kuma.cloud.lab.concurrent;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.LongAccumulator;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 汇总两个工作线程的负数读数，观察单位元和安全的重置时机。 */
public final class LongAccumulatorLesson {
    private LongAccumulatorLesson() {}

    public static void main(String[] args) throws Exception {
        var peak = new LongAccumulator(Long::max, Long.MIN_VALUE);
        var zeroSeed = new LongAccumulator(Long::max, 0);
        workers(2, pool -> {
            var start = new CountDownLatch(1);
            var first = pool.submit(() -> {
                record(start, peak, zeroSeed, List.of(-12L, -5L));
                return null;
            });
            var second = pool.submit(() -> {
                record(start, peak, zeroSeed, List.of(-3L, -19L));
                return null;
            });
            start.countDown();
            get(first);
            get(second);
        });

        long maximum = peak.get();
        long seededMaximum = zeroSeed.get();
        check("取负数最大值时，单位元用 Long.MIN_VALUE 才能保留实际结果",
                maximum == -3 && seededMaximum == 0, List.of(maximum, seededMaximum));

        // 生产者都已结束，此时取值并重置不会与其他更新竞争。
        long previousWindow = peak.getThenReset();
        long afterReset = peak.get();
        peak.accumulate(-8);
        check("取值并重置后，下一批从单位元重新开始",
                previousWindow == -3 && afterReset == Long.MIN_VALUE && peak.get() == -8,
                List.of(previousWindow, afterReset, peak.get()));
    }

    private static void record(CountDownLatch start, LongAccumulator peak, LongAccumulator zeroSeed, List<Long> values)
            throws InterruptedException {
        await(start);
        for (long value : values) {
            peak.accumulate(value);
            zeroSeed.accumulate(value);
        }
    }
}
