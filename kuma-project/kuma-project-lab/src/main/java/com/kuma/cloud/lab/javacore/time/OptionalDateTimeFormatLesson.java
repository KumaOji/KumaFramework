package com.kuma.cloud.lab.javacore.time;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.time.temporal.ChronoField;
import java.util.List;
import java.util.Locale;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用嵌套可选段接收三种排课时间写法，缺省字段按零填充。 */
public final class OptionalDateTimeFormatLesson {
    private OptionalDateTimeFormatLesson() {}

    public static void main(String[] args) {
        var format = new DateTimeFormatterBuilder()
                .append(DateTimeFormatter.ISO_LOCAL_DATE)
                .optionalStart()
                    .appendLiteral('T').appendPattern("HH:mm")
                    .optionalStart().appendPattern(":ss").optionalEnd()
                .optionalEnd()
                .parseDefaulting(ChronoField.HOUR_OF_DAY, 0)
                .parseDefaulting(ChronoField.MINUTE_OF_HOUR, 0)
                .parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0)
                .toFormatter(Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

        var date = LocalDateTime.parse("2028-02-29", format);
        var minutes = LocalDateTime.parse("2028-02-29T09:30", format);
        var seconds = LocalDateTime.parse("2028-02-29T09:30:45", format);
        check("日期、到分钟和到秒的输入都能解析，缺省时分秒补零",
                date.equals(LocalDateTime.of(2028, 2, 29, 0, 0))
                        && minutes.equals(LocalDateTime.of(2028, 2, 29, 9, 30))
                        && seconds.equals(LocalDateTime.of(2028, 2, 29, 9, 30, 45)),
                List.of(date, minutes, seconds));

        List<String> invalid = List.of("2027-02-29", "2028-02-29T24:00", "2028-02-29T09");
        check("可选段允许省略整个时间，严格解析仍拒绝非法日期和不完整时间",
                invalid.stream().allMatch(input -> rejects(format, input)), invalid);
    }

    private static boolean rejects(DateTimeFormatter format, String input) {
        try {
            LocalDateTime.parse(input, format);
            return false;
        } catch (DateTimeParseException expected) {
            return true;
        }
    }
}
