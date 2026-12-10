package com.kuma.cloud.lab.spring.config;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 @Configuration 开关对 @Bean 方法间调用的影响。 */
public final class SpringBeanMethodsLesson {
    private SpringBeanMethodsLesson() {}

    record Catalog(String title) {}

    record Shelf(Catalog catalog) {}

    static class LessonBeans {
        @Bean
        Catalog catalog() {
            return new Catalog("Java");
        }

        @Bean
        Shelf directCallShelf() {
            return new Shelf(catalog());
        }

        @Bean
        Shelf injectedShelf(Catalog catalog) {
            return new Shelf(catalog);
        }
    }

    @Configuration
    static class ProxiedBeans extends LessonBeans {}

    @Configuration(proxyBeanMethods = false)
    static class UnproxiedBeans extends LessonBeans {}

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(ProxiedBeans.class)) {
            Catalog managed = context.getBean(Catalog.class);
            Shelf direct = context.getBean("directCallShelf", Shelf.class);
            // 容器增强了配置类。配置类内部调用 catalog() 时，会读取已注册的单例 Bean。
            check("默认配置类会拦截 @Bean 方法间的调用",
                    direct.catalog() == managed, direct.catalog() == managed);
        }

        try (var context = new AnnotationConfigApplicationContext(UnproxiedBeans.class)) {
            Catalog managed = context.getBean(Catalog.class);
            Shelf direct = context.getBean("directCallShelf", Shelf.class);
            // 关掉方法代理后，catalog() 是普通的 Java 调用。new 产生一个内容相等的另一个对象。
            check("关闭方法代理后直接调用得到的是另一个实例",
                    direct.catalog() != managed && direct.catalog().equals(managed), direct.catalog());

            // 用 @Bean 方法参数声明依赖，由容器传入托管实例，配置类是否采用代理都可以工作。
            Shelf injected = context.getBean("injectedShelf", Shelf.class);
            check("方法参数注入得到容器中的单例", injected.catalog() == managed, injected.catalog() == managed);
        }
    }
}
