package com.kuma.cloud.lab.spring.context;

import org.springframework.context.NoSuchMessageException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.List;
import java.util.Locale;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 Spring MessageSource 查询 UTF-8 文案、填充占位符和处理缺失键。 */
public final class SpringMessageSourceLesson {
    private SpringMessageSourceLesson() {}

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext()) {
            // 名称 messageSource 是上下文识别消息源的约定。basename 省略 .properties 和语言后缀。
            context.registerBean("messageSource", ResourceBundleMessageSource.class, SpringMessageSourceLesson::messageSource);
            context.refresh();

            Object[] argsForMessage = {"Ada"};
            String chinese = context.getMessage("course.welcome", argsForMessage, Locale.SIMPLIFIED_CHINESE);
            String fallback = context.getMessage("course.welcome", argsForMessage, Locale.JAPANESE);
            check("中文资源填充姓名，缺少日文资源时读取基础文件",
                    chinese.equals("你好，Ada！") && fallback.equals("Welcome, Ada!"), List.of(chinese, fallback));

            // 提供参数时使用 MessageFormat。资源里的两个单引号会显示为一个字面单引号。
            String owner = context.getMessage("course.owner", argsForMessage, Locale.ENGLISH);
            check("MessageFormat 保留姓名后的单引号", owner.equals("Ada's lesson"), owner);

            String inherited = context.getMessage("course.owner", argsForMessage, Locale.SIMPLIFIED_CHINESE);
            check("存在中文资源但缺少当前键时，仍可从基础文件读取", owner.equals(inherited), inherited);

            var explicitDefault = messageSource();
            explicitDefault.setDefaultLocale(Locale.CHINESE);
            String configured = explicitDefault.getMessage("course.welcome", argsForMessage, Locale.JAPANESE);
            check("显式默认语言让没有日文资源的请求回退到中文",
                    fallback.equals("Welcome, Ada!") && configured.equals(chinese), List.of(fallback, configured));

            String missing = context.getMessage("course.missing", null, "暂无文案", Locale.SIMPLIFIED_CHINESE);
            check("含默认消息的重载在缺键时返回默认文案", missing.equals("暂无文案"), missing);
            try {
                context.getMessage("course.missing", null, Locale.SIMPLIFIED_CHINESE);
                throw new IllegalStateException("没有默认消息时应该报告缺键");
            } catch (NoSuchMessageException expected) {
                check("无需回退的调用能暴露缺失配置", true, expected.getClass().getSimpleName());
            }
        }
    }

    private static ResourceBundleMessageSource messageSource() {
        var messages = new ResourceBundleMessageSource();
        messages.setBasename("lab-i18n/messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        return messages;
    }
}
