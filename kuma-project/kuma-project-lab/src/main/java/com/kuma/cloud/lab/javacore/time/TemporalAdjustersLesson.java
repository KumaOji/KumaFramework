package com.kuma.cloud.lab.javacore.time;

import java.time.LocalDate;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.time.DayOfWeek.MONDAY;
import static java.time.temporal.TemporalAdjusters.dayOfWeekInMonth;
import static java.time.temporal.TemporalAdjusters.firstInMonth;
import static java.time.temporal.TemporalAdjusters.lastDayOfMonth;
import static java.time.temporal.TemporalAdjusters.lastInMonth;
import static java.time.temporal.TemporalAdjusters.next;
import static java.time.temporal.TemporalAdjusters.nextOrSame;
import static java.time.temporal.TemporalAdjusters.ofDateAdjuster;

/** 用排课日期比较包含当天、严格下一个和月内序号三种规则。 */
public final class TemporalAdjustersLesson {
    private TemporalAdjustersLesson() {}

    public static void main(String[] args) {
        var monday = LocalDate.of(2028, 2, 28);
        var currentOrNext = monday.with(nextOrSame(MONDAY));
        var following = monday.with(next(MONDAY));
        check("周一使用 nextOrSame 保留当天，next 移到下一周",
                currentOrNext.equals(monday) && following.equals(LocalDate.of(2028, 3, 6)),
                List.of(currentOrNext, following));

        var first = monday.with(firstInMonth(MONDAY));
        var last = monday.with(lastInMonth(MONDAY));
        var fifth = monday.with(dayOfWeekInMonth(5, MONDAY));
        check("二月的第五个周一跨到三月，最后一个周一仍在二月",
                first.equals(LocalDate.of(2028, 2, 7)) && last.equals(monday) && fifth.equals(following)
                        && monday.with(lastDayOfMonth()).equals(LocalDate.of(2028, 2, 29)),
                List.of(first, last, fifth));

        // 示例只排除周六和周日，节假日需要另行提供日历。
        var nextWeekday = ofDateAdjuster(date -> date.plusDays(switch (date.getDayOfWeek()) {
            case FRIDAY -> 3;
            case SATURDAY -> 2;
            default -> 1;
        }));
        var friday = LocalDate.of(2028, 2, 25);
        check("自定义调整器从周五跳到周一，从周一走到周二",
                friday.with(nextWeekday).equals(monday)
                        && monday.with(nextWeekday).equals(LocalDate.of(2028, 2, 29)),
                List.of(friday.with(nextWeekday), monday.with(nextWeekday)));
    }
}
