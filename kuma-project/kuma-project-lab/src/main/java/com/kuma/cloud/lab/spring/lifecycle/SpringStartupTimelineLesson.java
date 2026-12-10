package com.kuma.cloud.lab.spring.lifecycle;

import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;
import org.springframework.boot.context.metrics.buffering.StartupTimeline.TimelineEvent;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.metrics.ApplicationStartup;
import org.springframework.core.metrics.StartupStep;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 从 Spring Boot 的启动时间线读出 Bean 实例化和其中的自定义步骤。 */
public final class SpringStartupTimelineLesson {
    private static final String INDEX_STEP = "kuma.lesson.index";
    private static final String INSTANTIATE_STEP = "spring.beans.instantiate";

    private SpringStartupTimelineLesson() {}

    public static void main(String[] args) {
        var startup = new BufferingApplicationStartup(256);
        try (var context = new AnnotationConfigApplicationContext()) {
            // 在 refresh 前安装 Boot 的记录器，才能捕获容器创建 Bean 的步骤。
            context.setApplicationStartup(startup);
            context.register(LessonConfig.class);
            context.refresh();
            var index = context.getBean(LessonIndex.class);
            var snapshot = startup.getBufferedTimeline().getEvents();
            var instantiate = snapshot.stream().map(TimelineEvent::getStartupStep)
                    .filter(step -> step.getName().equals(INSTANTIATE_STEP) && hasTag(step, "beanName", "lessonIndex"))
                    .findFirst().orElseThrow();
            var custom = snapshot.stream().filter(event -> event.getStartupStep().getName().equals(INDEX_STEP))
                    .findFirst().orElseThrow();
            var customStep = custom.getStartupStep();
            check("自定义索引步骤位于 lessonIndex 的实例化步骤内",
                    Long.valueOf(instantiate.getId()).equals(customStep.getParentId())
                            && hasTag(customStep, "subject", index.subject()) && !custom.getDuration().isNegative(),
                    customStep.getName() + " / " + index.subject());

            var drained = startup.drainBufferedTimeline().getEvents();
            check("查看快照保留缓冲，取出时间线后缓冲为空",
                    drained.size() == snapshot.size() && startup.getBufferedTimeline().getEvents().isEmpty(),
                    drained.size());
        }
    }

    private static boolean hasTag(StartupStep step, String key, String value) {
        for (StartupStep.Tag tag : step.getTags()) {
            if (key.equals(tag.getKey()) && value.equals(tag.getValue())) {
                return true;
            }
        }
        return false;
    }

    @Configuration(proxyBeanMethods = false)
    static class LessonConfig {
        @Bean
        LessonIndex lessonIndex(ApplicationStartup startup) {
            var step = startup.start(INDEX_STEP).tag("subject", "Java");
            try {
                return new LessonIndex("Java");
            } finally {
                step.end();
            }
        }
    }

    record LessonIndex(String subject) {}
}
