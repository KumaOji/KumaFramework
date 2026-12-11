package com.kuma.cloud.lab.javacore.time;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 注入时钟验证报名开始和截止的瞬时时间边界。 */
public final class ClockWindowLesson {
    private ClockWindowLesson() {}

    private enum Status {
        UPCOMING, OPEN, CLOSED
    }

    private record Enrollment(Instant opensAt, Instant closesAt) {
        Status status(Clock clock) {
            Instant now = clock.instant();
            if (now.isBefore(opensAt)) {
                return Status.UPCOMING;
            }
            return now.isBefore(closesAt) ? Status.OPEN : Status.CLOSED;
        }
    }

    public static void main(String[] args) {
        var duration = Duration.ofHours(2);
        var opening = Clock.fixed(Instant.parse("2028-03-01T00:00:00Z"), ZoneOffset.UTC);
        var enrollment = new Enrollment(opening.instant(), opening.instant().plus(duration));

        Clock before = Clock.offset(opening, Duration.ofNanos(-1));
        Clock lastMoment = Clock.offset(opening, duration.minusNanos(1));
        Clock closing = Clock.offset(opening, duration);
        List<Status> statuses = List.of(enrollment.status(before), enrollment.status(opening),
                enrollment.status(lastMoment), enrollment.status(closing));
        check("开始时立即开放，截止时立即关闭",
                statuses.equals(List.of(Status.UPCOMING, Status.OPEN, Status.OPEN, Status.CLOSED)), statuses);

        Clock losAngeles = closing.withZone(ZoneId.of("America/Los_Angeles"));
        LocalDate utcDate = LocalDate.now(closing);
        LocalDate localDate = LocalDate.now(losAngeles);
        check("时区改变显示日期，同一瞬时的报名状态保持一致",
                utcDate.equals(LocalDate.of(2028, 3, 1)) && localDate.equals(LocalDate.of(2028, 2, 29))
                        && losAngeles.instant().equals(closing.instant()) && enrollment.status(losAngeles) == Status.CLOSED,
                List.of(utcDate, localDate, enrollment.status(losAngeles)));
    }
}
