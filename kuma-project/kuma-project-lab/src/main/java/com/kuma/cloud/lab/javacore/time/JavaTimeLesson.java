package com.kuma.cloud.lab.javacore.time;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习固定时钟、时区和按日历或实际时长推进时间。 */
public final class JavaTimeLesson {
    private JavaTimeLesson() {}

    public static void main(String[] args) {
        // Instant 表示时间线上的一个时刻。转换成哪一天，取决于业务使用的时区。
        Instant instant = Instant.parse("2026-01-01T00:30:00Z");
        ZoneId newYork = ZoneId.of("America/New_York");
        LocalDate utcDay = LocalDate.now(Clock.fixed(instant, ZoneOffset.UTC));
        LocalDate newYorkDay = LocalDate.now(Clock.fixed(instant, newYork));
        check("同一时刻在 UTC 已跨年，在纽约仍是前一天",
                utcDay.equals(LocalDate.of(2026, 1, 1)) && newYorkDay.equals(LocalDate.of(2025, 12, 31)),
                utcDay + " / " + newYorkDay);

        // 2026 年纽约从 3 月 8 日开始使用夏令时。plusDays 保持本地钟点，plus(Duration) 增加实际时长。
        ZonedDateTime start = ZonedDateTime.of(2026, 3, 7, 12, 0, 0, 0, newYork);
        ZonedDateTime nextNoon = start.plusDays(1);
        ZonedDateTime after24Hours = start.plus(Duration.ofHours(24));
        Duration elapsed = Duration.between(start, nextNoon);
        check("明天中午只过了 23 小时，过满 24 小时则到下午 1 点",
                nextNoon.getHour() == 12 && after24Hours.getHour() == 13 && elapsed.equals(Duration.ofHours(23)),
                nextNoon + " / " + after24Hours + " / " + elapsed);

        checkGap(newYork);

        // 纽约结束夏令时时，本地 01:30 出现两次。只保存 LocalDateTime 无法指出到底是哪一次。
        LocalDateTime overlap = LocalDateTime.of(2026, 11, 1, 1, 30);
        ZonedDateTime earlier = overlap.atZone(newYork).withEarlierOffsetAtOverlap();
        ZonedDateTime later = overlap.atZone(newYork).withLaterOffsetAtOverlap();
        check("同一个本地钟点可以对应两个相隔一小时的真实时刻",
                earlier.toLocalDateTime().equals(later.toLocalDateTime())
                        && !earlier.getOffset().equals(later.getOffset())
                        && Duration.between(earlier.toInstant(), later.toInstant()).equals(Duration.ofHours(1)),
                earlier + " / " + later);

        // 自定义格式默认用 SMART 解析，可能把不存在的日期调整到当月末日。
        String invalid = "2026-02-30";
        DateTimeFormatter format = DateTimeFormatter.ofPattern("uuuu-MM-dd");
        LocalDate adjusted = LocalDate.parse(invalid, format);
        check("默认 SMART 将 2 月 30 日调整成 2 月 28 日",
                adjusted.equals(LocalDate.of(2026, 2, 28)), adjusted);

        // 接收必须合法的日期时使用 STRICT。格式中的 uuuu 表示年份，严格模式下无需额外提供纪元。
        DateTimeFormatter strict = format.withResolverStyle(ResolverStyle.STRICT);
        try {
            LocalDate.parse(invalid, strict);
            throw new IllegalStateException("无效日期应该被拒绝");
        } catch (DateTimeParseException expected) {
            LocalDate leapDay = LocalDate.parse("2028-02-29", strict);
            check("严格模式拒绝无效日期，接受合法闰日", leapDay.equals(LocalDate.of(2028, 2, 29)), leapDay);
        }
    }

    private static void checkGap(ZoneId zone) {
        LocalDateTime missing = LocalDateTime.of(2026, 3, 8, 2, 30);
        var offsets = zone.getRules().getValidOffsets(missing);
        ZonedDateTime shifted = missing.atZone(zone);
        check("春季跳时的 02:30 没有有效偏移量，atZone 将它顺延到 03:30",
                offsets.isEmpty() && shifted.toLocalDateTime().equals(missing.plusHours(1))
                        && shifted.getOffset().equals(ZoneOffset.ofHours(-4)),
                offsets + " / " + shifted);

        try {
            ZonedDateTime.ofStrict(missing, ZoneOffset.ofHours(-5), zone);
            throw new AssertionError("ofStrict 应拒绝时区规则中不存在的本地时间");
        } catch (DateTimeException expected) {
            check("ofStrict 拒绝春季跳时中不存在的 02:30", true, expected.getMessage());
        }
    }
}
