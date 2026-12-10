package com.kuma.cloud.lab.spring.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.AbstractEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Map;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 Spring Boot 的属性条件控制独立容器中的 Bean 注册。 */
public final class SpringConditionalBeanLesson {
    private static final String PREFIX = "lesson.notifications";
    private static final String ENABLED = PREFIX + ".enabled";

    private SpringConditionalBeanLesson() {}

    record Notifier(String name) {}

    // 仅通过 main 显式注册这个配置类，避免被 LabApplication 的组件扫描带入正常服务。
    static class LessonBeans {
        @Bean
        @ConditionalOnProperty(prefix = PREFIX, name = "enabled", havingValue = "true")
        Notifier strictNotifier() {
            return new Notifier("strict");
        }

        @Bean
        @ConditionalOnProperty(prefix = PREFIX, name = "enabled")
        Notifier permissiveNotifier() {
            return new Notifier("permissive");
        }
    }

    public static void main(String[] args) {
        Set<String> missing = registered(Map.of());
        Set<String> disabled = registered(Map.of(ENABLED, "false"));
        Set<String> enabled = registered(Map.of(ENABLED, "true"));
        check("缺失或 false 时无通知 Bean，true 时两个条件都匹配",
                missing.isEmpty() && disabled.isEmpty() && enabled.equals(Set.of("strictNotifier", "permissiveNotifier")),
                enabled);

        // 省略 havingValue 默认接受除 false 外的属性值，拼写错误 treu 也可能触发注册。
        Set<String> misspelled = registered(Map.of(ENABLED, "treu"));
        check("严格条件要求 true，能拒绝拼错的值",
                misspelled.equals(Set.of("permissiveNotifier")), misspelled);
    }

    private static Set<String> registered(Map<String, Object> properties) {
        // 每次创建独立环境，只放入当前案例的属性。Bean 条件在 refresh 阶段解析。
        var environment = new AbstractEnvironment() {};
        environment.getPropertySources().addFirst(new MapPropertySource("lesson-properties", properties));
        try (var context = new AnnotationConfigApplicationContext()) {
            context.setEnvironment(environment);
            context.register(LessonBeans.class);
            context.refresh();
            return Set.copyOf(context.getBeansOfType(Notifier.class).keySet());
        }
    }
}
