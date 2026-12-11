package com.kuma.cloud.lab.spring.mvc;

import org.springframework.core.convert.ConversionService;
import org.springframework.format.Formatter;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.text.ParseException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;
import java.util.Locale;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 用同一个 Formatter 按请求语言解析日期参数并格式化响应。 */
public final class SpringMvcFormatterLesson {
    private static final String PATH = "/lesson/date";
    private static final String DEFAULT_PATH = PATH + "/default";
    private static final String SAMPLE_DATE = "03/05/2028";

    private SpringMvcFormatterLesson() {}

    public static void main(String[] args) throws Exception {
        var conversion = new DefaultFormattingConversionService();
        conversion.addFormatter(new LessonDateFormatter());

        var locales = new AcceptHeaderLocaleResolver();
        locales.setSupportedLocales(List.of(Locale.US, Locale.UK));
        locales.setDefaultLocale(Locale.US);
        var mvc = MockMvcBuilders.standaloneSetup(new DateController(conversion))
                .setConversionService(conversion)
                .setLocaleResolver(locales)
                .build();

        verifyDate(mvc, "en-US", "2028-03-05 / 03/06/2028");
        verifyDate(mvc, "en-GB", "2028-05-03 / 04/05/2028");

        verifyMissingDay(mvc.perform(get(PATH)).andReturn(), false);
        verifyMissingDay(mvc.perform(get(PATH).param("day", "")).andReturn(), true);

        var defaultFromMissing = mvc.perform(get(DEFAULT_PATH)).andReturn().getResponse();
        var defaultFromEmpty = mvc.perform(get(DEFAULT_PATH).param("day", "")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "en-GB")).andReturn().getResponse();
        check("缺省和空值都使用默认文本，随后按请求语言解析",
                defaultFromMissing.getStatus() == 200 && defaultFromEmpty.getStatus() == 200
                        && "2028-03-05 / 03/06/2028".equals(defaultFromMissing.getContentAsString())
                        && "2028-05-03 / 04/05/2028".equals(defaultFromEmpty.getContentAsString()),
                List.of(defaultFromMissing.getContentAsString(), defaultFromEmpty.getContentAsString()));

        var invalid = mvc.perform(get(DEFAULT_PATH).param("day", "02/29/2027").header(HttpHeaders.ACCEPT_LANGUAGE, "en-US"))
                .andReturn();
        check("显式传入非闰年的 2 月 29 日仍返回 400，转换失败不会使用默认值",
                invalid.getResponse().getStatus() == 400
                        && invalid.getResolvedException() instanceof MethodArgumentTypeMismatchException mismatch
                        && mismatch.getName().equals("day"),
                invalid.getResponse().getStatus());
    }

    private static void verifyMissingDay(MvcResult result, boolean missingAfterConversion) {
        var failure = result.getResolvedException();
        String input = missingAfterConversion ? "空日期" : "缺少日期参数";
        check(input + "触发日期参数缺失，记录缺失发生的阶段",
                result.getResponse().getStatus() == 400
                        && failure instanceof MissingServletRequestParameterException missing
                        && "day".equals(missing.getParameterName())
                        && missing.isMissingAfterConversion() == missingAfterConversion,
                failure);
    }

    private static void verifyDate(MockMvc mvc, String language, String expected) throws Exception {
        var response = mvc.perform(get(PATH).param("day", SAMPLE_DATE).header(HttpHeaders.ACCEPT_LANGUAGE, language))
                .andReturn().getResponse();
        String body = response.getContentAsString();
        check("同一输入按请求语言解析，次日也按该语言格式化",
                response.getStatus() == 200 && expected.equals(body), language + " / " + body);
    }

    private record LessonDate(LocalDate value) {}

    private static final class LessonDateFormatter implements Formatter<LessonDate> {
        private static DateTimeFormatter forLocale(Locale locale) {
            // LocaleResolver 只选择这两种语言。显式格式使示例的日月顺序一目了然。
            String pattern = Locale.UK.equals(locale) ? "dd/MM/uuuu" : "MM/dd/uuuu";
            return DateTimeFormatter.ofPattern(pattern, locale).withResolverStyle(ResolverStyle.STRICT);
        }

        @Override
        public LessonDate parse(String text, Locale locale) throws ParseException {
            try {
                return new LessonDate(LocalDate.parse(text, forLocale(locale)));
            } catch (DateTimeParseException invalidDate) {
                var failure = new ParseException("无效的课程日期", invalidDate.getErrorIndex());
                failure.initCause(invalidDate);
                throw failure;
            }
        }

        @Override
        public String print(LessonDate date, Locale locale) {
            return forLocale(locale).format(date.value());
        }
    }

    @RestController
    static class DateController {
        private final ConversionService conversion;

        DateController(ConversionService conversion) {
            this.conversion = conversion;
        }

        @GetMapping(path = PATH, produces = MediaType.TEXT_PLAIN_VALUE)
        String dates(@RequestParam("day") LessonDate day) {
            return formatDate(day);
        }

        @GetMapping(path = DEFAULT_PATH, produces = MediaType.TEXT_PLAIN_VALUE)
        String datesWithDefault(@RequestParam(name = "day", defaultValue = SAMPLE_DATE) LessonDate day) {
            return formatDate(day);
        }

        private String formatDate(LessonDate day) {
            var tomorrow = new LessonDate(day.value().plusDays(1));
            return day.value() + " / " + conversion.convert(tomorrow, String.class);
        }
    }
}
