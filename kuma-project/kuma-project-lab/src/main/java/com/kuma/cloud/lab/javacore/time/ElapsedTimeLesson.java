package com.kuma.cloud.lab.javacore.time;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.LongSupplier;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用可控计数器验证单调计时和长整型计数回绕时的超时判断。 */
public final class ElapsedTimeLesson {
    private ElapsedTimeLesson() {}

    private record Timeout(LongSupplier ticks, long started, long limitNanos) {
        static Timeout start(LongSupplier ticks, Duration duration) {
            long nanos = duration.toNanos();
            if (nanos < 0) {
                throw new IllegalArgumentException("超时长度不能为负");
            }
            return new Timeout(ticks, ticks.getAsLong(), nanos);
        }

        long elapsedNanos() {
            // 比较同一计时源两次采样的差值。实际超时场景可传入 System::nanoTime。
            return ticks.getAsLong() - started;
        }

        boolean expired() {
            return elapsedNanos() >= limitNanos;
        }
    }

    public static void main(String[] args) {
        // 计时值只用于求差，可以落在任意长整型位置。让模拟计数器在这次实验中回绕。
        var ticks = new AtomicLong(Long.MAX_VALUE - 4);
        Timeout timeout = Timeout.start(ticks::get, Duration.ofNanos(5));

        ticks.addAndGet(3);
        check("计时已过 3 纳秒，但尚未超过 5 纳秒预算",
                timeout.elapsedNanos() == 3 && !timeout.expired(), timeout.elapsedNanos());

        ticks.addAndGet(2);
        // 直接比较计数值会受符号回绕影响。对于远小于 long 范围的时间跨度，减法结果仍正确。
        check("计数回绕为负值后，差值仍为 5 纳秒并正确触发超时",
                ticks.get() < 0 && timeout.elapsedNanos() == 5 && timeout.expired(),
                ticks.get() + " / " + timeout.elapsedNanos());
    }
}
