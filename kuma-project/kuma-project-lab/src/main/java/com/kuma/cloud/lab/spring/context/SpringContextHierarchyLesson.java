package com.kuma.cloud.lab.spring.context;

import org.springframework.beans.factory.BeanFactoryUtils;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用两个独立容器观察 Bean 查询、同名遮蔽与事件传播方向。 */
public final class SpringContextHierarchyLesson {
    private SpringContextHierarchyLesson() {}

    record Label(String value) {}

    private static final class LessonEvent extends ApplicationEvent {
        private final String title;

        LessonEvent(Object source, String title) {
            super(source);
            this.title = title;
        }
    }

    private record Recorder(List<String> titles) implements ApplicationListener<LessonEvent> {
        @Override
        public void onApplicationEvent(LessonEvent event) {
            titles.add(event.title);
        }
    }

    public static void main(String[] args) {
        List<String> parentEvents = new ArrayList<>();
        try (var parent = new AnnotationConfigApplicationContext()) {
            parent.registerBean("mode", Label.class, () -> new Label("parent"));
            parent.registerBean("shared", Label.class, () -> new Label("shared"));
            parent.addApplicationListener(new Recorder(parentEvents));
            parent.refresh();

            List<String> childEvents = new ArrayList<>();
            try (var child = new AnnotationConfigApplicationContext()) {
                child.setParent(parent);
                child.registerBean("mode", Label.class, () -> new Label("child"));
                child.addApplicationListener(new Recorder(childEvents));
                child.refresh();

                // 先查子容器名称，未找到时继续查父容器。同名 mode 的两个实例同时存在。
                check("子容器可读取 shared，也用本地的 mode 遮蔽父容器同名项",
                        child.getBean("shared") == parent.getBean("shared")
                                && "child".equals(child.getBean("mode", Label.class).value())
                                && "parent".equals(parent.getBean("mode", Label.class).value()),
                        child.getBean("mode"));

                // getBeansOfType 枚举本地定义。显式使用 BeanFactoryUtils 才包含祖先容器中的未遮蔽项。
                var local = child.getBeansOfType(Label.class);
                var inherited = BeanFactoryUtils.beansOfTypeIncludingAncestors(child, Label.class);
                check("本地枚举只列 mode，包含祖先时还可看到 shared",
                        local.keySet().equals(Set.of("mode")) && inherited.keySet().equals(Set.of("mode", "shared"))
                                && inherited.get("mode") == local.get("mode"), List.of(local.keySet(), inherited.keySet()));

                // 子容器事件向父容器传播。父容器发布的事件不会向下通知各子容器。
                child.publishEvent(new LessonEvent(child, "child-event"));
                parent.publishEvent(new LessonEvent(parent, "parent-event"));
                check("父收到两条事件，子只收到本地事件",
                        parentEvents.equals(List.of("child-event", "parent-event"))
                                && childEvents.equals(List.of("child-event")), List.of(parentEvents, childEvents));
            }
            check("关闭子容器后父容器仍可提供 Bean", parent.isActive() && parent.containsBean("shared"), parent.isActive());
        }
    }
}
