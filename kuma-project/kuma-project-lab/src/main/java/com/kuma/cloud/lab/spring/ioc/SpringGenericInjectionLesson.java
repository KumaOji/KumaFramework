package com.kuma.cloud.lab.spring.ioc;

import org.springframework.beans.factory.NoUniqueBeanDefinitionException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.ResolvableType;

import java.util.Arrays;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察 Spring 如何用声明的泛型签名选择同一个接口的不同 Bean。 */
public final class SpringGenericInjectionLesson {
    private SpringGenericInjectionLesson() {}

    interface Reader<T> {
        T read();
    }

    record ReadingService(Reader<String> title, Reader<Integer> pages) {
        String summary() {
            return title.read() + " / " + pages.read() + " 页";
        }
    }

    static class LessonBeans {
        // @Bean 方法保留具体泛型返回值。两个 Reader 在运行时可有相同的接口，但声明信息不同。
        @Bean
        Reader<String> titleReader() {
            return () -> "Spring 容器";
        }

        @Bean
        Reader<Integer> pageReader() {
            return () -> 42;
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class, ReadingService.class)) {
            var service = context.getBean(ReadingService.class);
            check("参数携带泛型，Spring 给标题和页数各注入对应 Bean",
                    service.summary().equals("Spring 容器 / 42 页"), service.summary());

            // 只查找原始 Reader 类相当于省略了筛选条件，两个 Bean 都符合。
            try {
                context.getBean(Reader.class);
                throw new IllegalStateException("原始 Reader 类型不能选出唯一候选");
            } catch (NoUniqueBeanDefinitionException expected) {
                check("原始类型查找报告两个候选", expected.getNumberOfBeansFound() == 2, expected.getBeanNamesFound());
            }

            // 运行时主动查找也能传递参数化类型，避免把 getBean(Reader.class) 的结果手工强转。
            ResolvableType numericReader = ResolvableType.forClassWithGenerics(Reader.class, Integer.class);
            var selected = Arrays.asList(context.getBeanNamesForType(numericReader));
            check("ResolvableType 精确选出整数 Reader", selected.equals(List.of("pageReader")), selected);

            // 查询原始接口时，getIfUnique 可以用 null 表示多个同等候选；getIfAvailable 仍会报告歧义。
            var unspecified = context.getBeanProvider(Reader.class);
            var unique = unspecified.getIfUnique();
            check("未提供类型参数时，getIfUnique 找不到唯一 Reader", unique == null, unique);
            try {
                unspecified.getIfAvailable();
                throw new IllegalStateException("有多个候选时 getIfAvailable 应报告歧义");
            } catch (NoUniqueBeanDefinitionException expected) {
                check("getIfAvailable 不会把多个候选当作缺失", expected.getNumberOfBeansFound() == 2,
                        expected.getBeanNamesFound());
            }
        }
    }
}
