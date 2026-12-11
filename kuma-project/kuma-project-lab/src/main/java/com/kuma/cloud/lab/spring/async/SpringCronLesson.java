package com.kuma.cloud.lab.spring.async;

import org.springframework.scheduling.support.CronExpression;
import org.springframework.scheduling.support.CronTrigger;
import org.springframework.scheduling.support.SimpleTriggerContext;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 计算 Spring Cron 的时区、执行时间和任务超时后的补跑策略。 */
public final class SpringCronLesson {
    private SpringCronLesson() {}

    public static void main(String[] args) {
        // Spring cron 从秒开始，共六个字段。星期五 9 点之后，下次工作日上午任务在周一。
        ZoneId hongKong = ZoneId.of("Asia/Hong_Kong");
        ZonedDateTime friday = ZonedDateTime.of(2026, 12, 11, 9, 0, 0, 0, hongKong);
        var weekdays = CronExpression.parse("0 0 9 * * MON-FRI");
        var next = weekdays.next(friday);
        check("按香港本地时间跳过周末，周一 9 点执行",
                ZonedDateTime.of(2026, 12, 14, 9, 0, 0, 0, hongKong).equals(next), next);
        check("直接复制五字段 crontab 表达式无法解析",
                !CronExpression.isValidExpression("0 9 * * MON-FRI"), "缺秒字段");

        checkDaylightSavingTransitions();

        // 模拟计划 10:00、实际 10:01 开始、10:07 完成。用固定时钟计算，无需启动调度线程或等待。
        Instant finished = Instant.parse("2026-12-09T10:07:00Z");
        var history = new SimpleTriggerContext(Clock.fixed(finished, ZoneOffset.UTC));
        history.update(Instant.parse("2026-12-09T10:00:00Z"), Instant.parse("2026-12-09T10:01:00Z"), finished);
        String everyFiveMinutes = "0 */5 * * * *";
        Instant lenient = CronTrigger.forLenientExecution(everyFiveMinutes).nextExecution(history);
        Instant fixed = CronTrigger.forFixedExecution(everyFiveMinutes).nextExecution(history);

        // 完成时间驱动的策略跳过了 10:05。按上次计划时间推算的策略保留 10:05，可供调度器补跑。
        check("宽松策略下一次是 10:10，固定策略仍返回已错过的 10:05",
                Instant.parse("2026-12-09T10:10:00Z").equals(lenient)
                        && Instant.parse("2026-12-09T10:05:00Z").equals(fixed) && fixed.isBefore(finished),
                List.of(lenient, fixed));
    }

    private static void checkDaylightSavingTransitions() {
        ZoneId newYork = ZoneId.of("America/New_York");
        var atTwoThirty = CronExpression.parse("0 30 2 * * *");
        var beforeGap = LocalDateTime.of(2026, 3, 7, 2, 30).atZone(newYork);
        var afterGap = atTwoThirty.next(beforeGap);
        check("纽约春季跳过 02:30，下一次匹配是翌日的 02:30",
                LocalDateTime.of(2026, 3, 9, 2, 30).atZone(newYork).equals(afterGap), afterGap);

        var atOneThirty = CronExpression.parse("0 30 1 * * *");
        var beforeOverlap = LocalDateTime.of(2026, 10, 31, 1, 30).atZone(newYork);
        var first = atOneThirty.next(beforeOverlap);
        check("纽约秋季的第一次 01:30 对应 05:30 UTC",
                first != null && Instant.parse("2026-11-01T05:30:00Z").equals(first.toInstant()), first);

        var second = atOneThirty.next(first);
        check("下一次匹配仍是本地 01:30，对应 06:30 UTC",
                second != null && first.toLocalDateTime().equals(second.toLocalDateTime())
                        && Instant.parse("2026-11-01T06:30:00Z").equals(second.toInstant()), second);
    }
}
