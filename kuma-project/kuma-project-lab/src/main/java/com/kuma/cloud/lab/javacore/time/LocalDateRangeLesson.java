package com.kuma.cloud.lab.javacore.time;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 record 表达左闭右开的课程日期区间。 */
public final class LocalDateRangeLesson {
    private LocalDateRangeLesson() {}

    private record DateRange(LocalDate start, LocalDate endExclusive) {
        DateRange {
            Objects.requireNonNull(start, "start");
            Objects.requireNonNull(endExclusive, "endExclusive");
            if (start.isAfter(endExclusive)) {
                throw new IllegalArgumentException("起始日期不能晚于结束日期");
            }
        }

        boolean contains(LocalDate day) {
            return !day.isBefore(start) && day.isBefore(endExclusive);
        }

        boolean overlaps(DateRange other) {
            LocalDate laterStart = start.isAfter(other.start) ? start : other.start;
            LocalDate earlierEnd = endExclusive.isBefore(other.endExclusive) ? endExclusive : other.endExclusive;
            return laterStart.isBefore(earlierEnd);
        }

        List<LocalDate> days() {
            return start.datesUntil(endExclusive).toList();
        }
    }

    public static void main(String[] args) {
        var feb28 = LocalDate.of(2028, 2, 28);
        var leapDay = LocalDate.of(2028, 2, 29);
        var mar1 = LocalDate.of(2028, 3, 1);
        var marchEnd = mar1.plusDays(2);

        var february = new DateRange(feb28, mar1);
        var march = new DateRange(mar1, marchEnd);
        var crossing = new DateRange(leapDay, marchEnd);
        var empty = new DateRange(leapDay, leapDay);
        var days = february.days();
        check("区间包含起始日和闰日，结束日留给下一个区间",
                days.equals(List.of(feb28, leapDay)) && february.contains(feb28) && !february.contains(mar1)
                        && march.contains(mar1), days);
        check("首尾相接的日期区间不重叠，跨越边界的区间与两侧都重叠",
                !february.overlaps(march) && crossing.overlaps(february) && crossing.overlaps(march),
                List.of(february, march, crossing));
        check("同日开始和结束得到空区间，即使位于另一个区间内部也不重叠",
                empty.days().isEmpty() && !empty.contains(leapDay) && !empty.overlaps(february) && !february.overlaps(empty),
                empty.days());

        try {
            new DateRange(mar1, feb28);
            throw new IllegalStateException("构造器应拒绝日期倒序");
        } catch (IllegalArgumentException expected) {
            check("构造阶段即拒绝结束日期早于起始日期的区间",
                    "起始日期不能晚于结束日期".equals(expected.getMessage()), expected.getMessage());
        }
    }
}
