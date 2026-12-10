package com.kuma.cloud.lab.spring.context;

import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.SimpleApplicationEventMulticaster;
import org.springframework.core.Ordered;
import org.springframework.util.ErrorHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较同步事件监听器的默认异常传播和自定义错误处理。 */
public final class SpringEventErrorLesson {
    private SpringEventErrorLesson() {}

    private static final class LessonEvent extends ApplicationEvent {
        LessonEvent(Object source) {
            super(source);
        }
    }

    private record Listener(int order, Consumer<LessonEvent> onEvent) implements ApplicationListener<LessonEvent>, Ordered {
        @Override
        public void onApplicationEvent(LessonEvent event) {
            onEvent.accept(event);
        }

        @Override
        public int getOrder() {
            return order;
        }
    }

    public static void main(String[] args) {
        List<String> steps = new ArrayList<>();
        try (var context = new AnnotationConfigApplicationContext()) {
            addListeners(context, steps);
            // 默认同步广播中，监听器直接在发布者线程运行。第一个监听器抛错会中止本次广播。
            try {
                context.publishEvent(new LessonEvent(context));
                throw new IllegalStateException("监听器异常应传播给发布者");
            } catch (IllegalArgumentException expected) {
                check("发布者得到原异常，后一监听器未执行",
                        "监听失败".equals(expected.getMessage()) && steps.equals(List.of("first")), steps);
            }
        }

        steps.clear();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean("applicationEventMulticaster", SimpleApplicationEventMulticaster.class, () -> {
                var multicaster = new SimpleApplicationEventMulticaster();
                ErrorHandler handler = error -> steps.add("error=" + error.getMessage());
                multicaster.setErrorHandler(handler);
                return multicaster;
            });
            addListeners(context, steps);
            context.publishEvent(new LessonEvent(context));
            // 这里的 ErrorHandler 记录错误后正常返回，广播可继续。第一个监听器已产生的记录仍然存在。
            check("错误处理器记录失败后，后一监听器继续执行",
                    steps.equals(List.of("first", "error=监听失败", "second")), steps);
        }
    }

    private static void addListeners(AnnotationConfigApplicationContext context, List<String> steps) {
        context.addApplicationListener(new Listener(20, event -> steps.add("second")));
        context.addApplicationListener(new Listener(10, event -> {
            steps.add("first");
            throw new IllegalArgumentException("监听失败");
        }));
        context.refresh();
    }
}
