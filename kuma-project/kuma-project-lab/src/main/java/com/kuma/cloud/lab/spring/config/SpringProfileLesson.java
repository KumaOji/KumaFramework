package com.kuma.cloud.lab.spring.config;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.AbstractEnvironment;

import java.util.List;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照默认 Profile、多个活动 Profile 和表达式匹配。 */
public final class SpringProfileLesson {
    private SpringProfileLesson() {}

    record RepositoryMode(String label) {}

    static class LessonBeans {
        @Bean
        @Profile("default")
        RepositoryMode defaultRepository() {
            return new RepositoryMode("默认读取");
        }

        @Bean
        @Profile("dev & !readonly")
        RepositoryMode writableRepository() {
            return new RepositoryMode("开发环境可写");
        }

        @Bean
        @Profile("readonly")
        RepositoryMode readOnlyRepository() {
            return new RepositoryMode("只读");
        }
    }

    public static void main(String[] args) {
        Set<String> defaults = modes();
        Set<String> dev = modes("dev");
        Set<String> devReadOnly = modes("dev", "readonly");
        check("default 单独使用，dev 启用写入，dev 加 readonly 时只注册只读实现",
                defaults.equals(Set.of("defaultRepository")) && dev.equals(Set.of("writableRepository"))
                        && devReadOnly.equals(Set.of("readOnlyRepository")),
                List.of(defaults, dev, devReadOnly));

        // default 只在没有活动 Profile 时启用。任意活动 Profile 都会关闭 default 的兜底行为。
        Set<String> unrelated = modes("metrics");
        check("只启用无关的 metrics 也会使 default 不再匹配", unrelated.isEmpty(), unrelated);
    }

    private static Set<String> modes(String... profiles) {
        // 在 refresh 前设置活动 Profile。这里用单独环境，避免受运行机器的系统变量影响。
        var environment = new AbstractEnvironment() {};
        environment.setActiveProfiles(profiles);
        try (var context = new AnnotationConfigApplicationContext()) {
            context.setEnvironment(environment);
            context.register(LessonBeans.class);
            context.refresh();
            return Set.copyOf(context.getBeansOfType(RepositoryMode.class).keySet());
        }
    }
}
