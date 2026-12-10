package com.kuma.cloud.lab.spring.lifecycle;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照单个 Bean 初始化完成和容器完成预实例化后的回调。 */
public final class SpringSmartSingletonLesson {
    private SpringSmartSingletonLesson() {}

    public static void main(String[] args) {
        List<String> events = new ArrayList<>();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean("eagerIndex", LessonIndex.class, () -> new LessonIndex("eager", events));
            context.registerBean("regularCatalog", InitializingBean.class,
                    () -> () -> events.add("catalog:initialized"));
            context.registerBean("lazyIndex", LessonIndex.class, () -> new LessonIndex("lazy", events),
                    definition -> definition.setLazyInit(true));
            context.refresh();

            List<String> atRefresh = List.copyOf(events);
            check("刷新完成时，两个普通单例的初始化先于预实例化完成回调",
                    atRefresh.size() == 3 && atRefresh.containsAll(List.of("eager:initialized", "catalog:initialized"))
                            && "eager:after-singletons".equals(atRefresh.getLast()), atRefresh);

            var lazy = context.getBean("lazyIndex", LessonIndex.class);
            check("首次查找会初始化延迟单例，但不再执行容器启动回调",
                    context.getBean("lazyIndex", LessonIndex.class) == lazy
                            && events.size() == atRefresh.size() + 1 && "lazy:initialized".equals(events.getLast()), events);
        }
    }

    private record LessonIndex(String name, List<String> events)
            implements InitializingBean, SmartInitializingSingleton {
        @Override
        public void afterPropertiesSet() {
            events.add(name + ":initialized");
        }

        @Override
        public void afterSingletonsInstantiated() {
            events.add(name + ":after-singletons");
        }
    }
}
