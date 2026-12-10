package com.kuma.cloud.lab.concurrent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.LongAdder;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 在两个并发写入者上对照 AtomicLong 发号与 LongAdder 统计。 */
public final class ConcurrentCountersLesson {
    private static final int PER_WORKER = 500;

    private ConcurrentCountersLesson() {}

    public static void main(String[] args) throws Exception {
        var serial = new AtomicLong();
        var counts = new ConcurrentHashMap<String, LongAdder>();
        workers(2, pool -> {
            var start = new CountDownLatch(1);
            var first = pool.submit(() -> issue(start, serial, counts));
            var second = pool.submit(() -> issue(start, serial, counts));
            start.countDown();

            var numbers = new HashSet<>(get(first));
            numbers.addAll(get(second));
            check("两批各 500 个发号结果都唯一",
                    numbers.size() == 1000 && serial.get() == 1000 && numbers.containsAll(List.of(1L, 1000L)),
                    numbers.size());
        });

        // 两个 Future 完成后读取稳定汇总。更新进行中，sum 并不是一个可用于发号的原子读取加更新操作。
        long java = counts.get("Java").sum();
        long spring = counts.get("Spring").sum();
        check("工作线程全部完成后，得到各主题的准确最终次数",
                java == 500 && spring == 500, List.of(java, spring));
    }

    private static List<Long> issue(CountDownLatch start, AtomicLong serial, ConcurrentHashMap<String, LongAdder> counts)
            throws InterruptedException {
        await(start);
        var numbers = new ArrayList<Long>(PER_WORKER);
        for (int index = 0; index < PER_WORKER; index++) {
            numbers.add(serial.incrementAndGet());
            String topic = index % 2 == 0 ? "Java" : "Spring";
            counts.computeIfAbsent(topic, key -> new LongAdder()).increment();
        }
        return numbers;
    }
}
