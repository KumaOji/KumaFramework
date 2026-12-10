package com.kuma.cloud.lab.spring.config;

import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.support.PropertySourcesPlaceholderConfigurer;
import org.springframework.core.env.AbstractEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.util.PlaceholderResolutionException;

import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照属性占位符、默认值、表达式和缺失属性的严格解析。 */
public final class SpringValuePlaceholderLesson {
    private SpringValuePlaceholderLesson() {}

    record CatalogView(@Value("${lesson.view.title:Java}") String title,
                       @Value("${lesson.view.page-size:5}") int pageSize,
                       @Value("#{2 * 3}") int columns) {}

    record RequiredTitle(@Value("${lesson.view.required-title}") String title) {}

    public static void main(String[] args) {
        try (var context = newContext(Map.of("lesson.view.title", "Spring"))) {
            context.register(CatalogView.class, RequiredTitle.class);
            context.refresh();
            var settings = context.getBean(CatalogView.class);
            check("属性覆盖标题，数字默认值转换成 int，表达式求值得到 6",
                    settings.equals(new CatalogView("Spring", 5, 6)), settings);

            // 普通 Spring 容器默认会保留未解析的字符串占位符。它仍可能成功创建 String 参数的 Bean。
            String unresolved = context.getBean(RequiredTitle.class).title();
            check("宽松解析保留缺失属性的占位符", "${lesson.view.required-title}".equals(unresolved), unresolved);
        }

        try (var strict = newContext(Map.of())) {
            // 注册后置处理器，让无法解析的必填属性在创建 Bean 时直接报错。
            strict.register(PropertySourcesPlaceholderConfigurer.class, RequiredTitle.class);
            try {
                strict.refresh();
                throw new IllegalStateException("严格模式应拒绝缺失的必填属性");
            } catch (BeanCreationException expected) {
                Throwable cause = expected.getMostSpecificCause();
                check("严格解析在刷新容器时定位缺失的属性",
                        cause instanceof PlaceholderResolutionException resolution
                                && resolution.getPlaceholder().equals("lesson.view.required-title"), cause.getMessage());
            }
        }
    }

    private static AnnotationConfigApplicationContext newContext(Map<String, Object> values) {
        var context = new AnnotationConfigApplicationContext();
        var environment = new AbstractEnvironment() {};
        environment.getPropertySources().addFirst(new MapPropertySource("lesson-values", values));
        context.setEnvironment(environment);
        return context;
    }
}
