package com.kuma.cloud.lab.spring.context;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用条件过滤同类型的事件，再把监听器的返回值作为后续事件发布。 */
public final class SpringConditionalEventLesson {
    private SpringConditionalEventLesson() {}

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonListeners.class)) {
            var listeners = context.getBean(LessonListeners.class);
            context.publishEvent(new CourseChanged("JAVA-25", false));
            context.publishEvent(new CourseChanged("SPRING-07", true));
            check("通用监听器记录草稿和其他课程，索引监听器未处理它们",
                    listeners.timeline.equals(List.of("seen:JAVA-25", "seen:SPRING-07")), listeners.timeline);

            context.publishEvent(new CourseChanged("JAVA-25", true));
            check("已发布的 Java 课程通过条件，监听器的返回值触发后续事件",
                    listeners.timeline.equals(List.of("seen:JAVA-25", "seen:SPRING-07", "seen:JAVA-25",
                            "index:JAVA-25", "indexed:JAVA-25")), listeners.timeline);
        }
    }

    public record CourseChanged(String code, boolean published) {}

    public record CourseIndexed(String code) {}

    static final class LessonListeners {
        private final List<String> timeline = new ArrayList<>();

        @Order(0)
        @EventListener
        void recordChange(CourseChanged change) {
            timeline.add("seen:" + change.code());
        }

        // #a0 按位置引用第一个参数，不依赖编译器是否保留参数名。
        @Order(1)
        @EventListener(condition = "#a0.published && #a0.code.startsWith('JAVA-')")
        CourseIndexed indexPublishedJava(CourseChanged change) {
            timeline.add("index:" + change.code());
            return new CourseIndexed(change.code());
        }

        @EventListener
        void recordIndex(CourseIndexed indexed) {
            timeline.add("indexed:" + indexed.code());
        }
    }
}
