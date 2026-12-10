package com.kuma.cloud.lab.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用一个可推进的计时器验证 DelayQueue 的到期规则。 */
public final class DelayQueueLesson {
    private DelayQueueLesson() {}

    private record Reminder(String title, long dueNanos, AtomicLong ticks) implements Delayed {
        @Override
        public long getDelay(TimeUnit unit) {
            return unit.convert(dueNanos - ticks.get(), TimeUnit.NANOSECONDS);
        }

        @Override
        public int compareTo(Delayed other) {
            // 本队列使用同一计时源和 Reminder 类型，按固定到期时刻排序。
            return Long.compare(dueNanos, ((Reminder) other).dueNanos());
        }
    }

    public static void main(String[] args) {
        var ticks = new AtomicLong();
        var queue = new DelayQueue<Reminder>();
        var later = new Reminder("复习 Spring", 20, ticks);
        var sooner = new Reminder("复习 Java", 10, ticks);
        queue.offer(later);
        queue.offer(sooner);

        // peek 可以查看最早到期项。poll 在它到期前返回 null，即使队列并不为空。
        check("共两项且 Java 排在队首，但尚无任务可取",
                queue.size() == 2 && queue.peek() == sooner && queue.poll() == null, queue.size());

        ticks.set(10);
        var available = new ArrayList<Reminder>();
        int drained = queue.drainTo(available);
        check("零延迟表示到期，批量取出也只取已到期项",
                drained == 1 && available.equals(List.of(sooner)) && queue.peek() == later && queue.poll() == null,
                available.stream().map(Reminder::title).toList());

        ticks.set(20);
        Reminder expired = queue.poll();
        check("推进到第二个到期时刻后取出 Spring，队列归空", expired == later && queue.isEmpty(), expired.title());
    }
}
