package com.kuma.cloud.lab.spring.lifecycle;

import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.BeanDefinitionRegistryPostProcessor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 在 Bean 定义注册阶段加入动态组件，再经工厂阶段配置和普通依赖注入。 */
public final class SpringBeanRegistryLesson {
    private static final String CATALOG = "lessonCatalog";

    private SpringBeanRegistryLesson() {}

    public static void main(String[] args) {
        List<String> events = new ArrayList<>();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(CatalogPage.class);

            // 普通工厂后置处理器先加入列表，但容器会先执行专门的定义注册阶段。
            context.addBeanFactoryPostProcessor(factory -> {
                check("工厂阶段已看到动态定义，单例尚未实例化",
                        factory.containsBeanDefinition(CATALOG) && !factory.containsSingleton(CATALOG), events);
                factory.getBeanDefinition(CATALOG).getConstructorArgumentValues().addIndexedArgumentValue(0, "Java");
                events.add("configure");
            });
            BeanDefinitionRegistryPostProcessor registrar = registry -> {
                var definition = BeanDefinitionBuilder.genericBeanDefinition(LessonCatalog.class)
                        .addConstructorArgValue("draft")
                        .addConstructorArgValue(events)
                        .getBeanDefinition();
                registry.registerBeanDefinition(CATALOG, definition);
                events.add("register");
            };
            context.addBeanFactoryPostProcessor(registrar);
            context.refresh();

            CatalogPage page = context.getBean(CatalogPage.class);
            check("先注册定义、再配置参数，最终由容器构造并注入同一个单例",
                    page.catalog() == context.getBean(CATALOG, LessonCatalog.class)
                            && "Java".equals(page.catalog().title)
                            && events.equals(List.of("register", "configure", "construct")), events);
        }
    }

    record CatalogPage(LessonCatalog catalog) {}

    static final class LessonCatalog {
        private final String title;

        LessonCatalog(String title, List<String> events) {
            this.title = title;
            events.add("construct");
        }
    }
}
