package com.kuma.cloud.lab.spring.context;

import org.springframework.context.ApplicationEvent;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.EventListener;
import org.springframework.core.ResolvableType;
import org.springframework.core.ResolvableTypeProvider;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 为同一个事件类提供运行时泛型参数，使 Spring 能按负载类型分发。 */
public final class SpringGenericEventLesson {
    private SpringGenericEventLesson() {}

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonListeners.class)) {
            LessonListeners listeners = context.getBean(LessonListeners.class);
            var course = new Updated<>(context, new Course("Java"));
            var enrollment = new Updated<>(context, new Enrollment(42));
            context.publishEvent(course);
            check("课程事件只进入课程监听器",
                    listeners.courses.equals(List.of("Java")) && listeners.enrollments.isEmpty(),
                    listeners.courses + " / " + listeners.enrollments);

            context.publishEvent(enrollment);
            check("同一个事件类按泛型实参分发给另一个监听器",
                    course.getClass() == enrollment.getClass()
                            && listeners.courses.equals(List.of("Java")) && listeners.enrollments.equals(List.of(42)),
                    listeners.courses + " / " + listeners.enrollments);
        }
    }

    record Course(String name) {}

    record Enrollment(int id) {}

    static final class Updated<T> extends ApplicationEvent implements ResolvableTypeProvider {
        private final T payload;

        Updated(Object source, T payload) {
            super(source);
            this.payload = payload;
        }

        @Override
        public ResolvableType getResolvableType() {
            return ResolvableType.forClassWithGenerics(Updated.class, ResolvableType.forInstance(payload));
        }
    }

    static final class LessonListeners {
        private final List<String> courses = new ArrayList<>();
        private final List<Integer> enrollments = new ArrayList<>();

        @EventListener
        void onCourse(Updated<Course> event) {
            courses.add(event.payload.name());
        }

        @EventListener
        void onEnrollment(Updated<Enrollment> event) {
            enrollments.add(event.payload.id());
        }
    }
}
