package com.kuma.cloud.lab.concurrent;

import java.time.Duration;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用同一条单调时间预算计算多步操作还可等待多久。 */
public final class ElapsedTimeBudgetLesson {
    private ElapsedTimeBudgetLesson() {}

    private record Budget(long startedAt, long allowance) {
        long remainingAt(long now) {
            // nanoTime 的起点任意，先相减得到耗时。给各步骤传剩余预算，不重新发放初始额度。
            long elapsed = now - startedAt;
            return Math.max(0, allowance - elapsed);
        }
    }

    public static void main(String[] args) {
        var hundredMs = Duration.ofMillis(100);
        var budget = new Budget(0, hundredMs.toNanos());
        long afterFirst = budget.remainingAt(Duration.ofMillis(30).toNanos());
        long afterSecond = budget.remainingAt(Duration.ofMillis(85).toNanos());
        long atDeadline = budget.remainingAt(hundredMs.toNanos());
        long exceeded = budget.remainingAt(Duration.ofMillis(125).toNanos());
        check("连续两步共享 100 毫秒预算，到期或超时后剩余值为零",
                afterFirst == Duration.ofMillis(70).toNanos() && afterSecond == Duration.ofMillis(15).toNanos()
                        && atDeadline == 0 && exceeded == 0,
                List.of(Duration.ofNanos(afterFirst), Duration.ofNanos(afterSecond), atDeadline, exceeded));

        // 构造跨过 long 最大值的样本，验证用差值仍可得到短间隔。
        long beforeWrap = Long.MAX_VALUE - 5;
        long afterWrap = Long.MIN_VALUE + 4;
        var wrappedBudget = new Budget(beforeWrap, 20);
        check("计时值越过 long 最大值后，短间隔的差值仍是 10 纳秒",
                afterWrap - beforeWrap == 10 && wrappedBudget.remainingAt(afterWrap) == 10,
                List.of(afterWrap - beforeWrap, wrappedBudget.remainingAt(afterWrap)));
    }
}
