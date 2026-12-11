package com.kuma.cloud.lab.spring.ioc;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 Bean 的默认候选、限定注入和按名称查找。 */
public final class SpringBeanCandidateLesson {
    private SpringBeanCandidateLesson() {}

    record Renderer(String style) {}

    record Reader(Renderer ordinary, Renderer qualified, ObjectProvider<Renderer> internal) {}

    static class LessonBeans {
        @Bean
        Renderer plainRenderer() {
            return new Renderer("plain");
        }

        @Bean(defaultCandidate = false)
        @Qualifier("report")
        Renderer reportRenderer() {
            return new Renderer("report");
        }

        @Bean(autowireCandidate = false)
        @Qualifier("internal")
        Renderer internalRenderer() {
            return new Renderer("internal");
        }

        @Bean
        Reader reader(Renderer ordinary, @Qualifier("report") Renderer qualified,
                      @Qualifier("internal") ObjectProvider<Renderer> internal) {
            return new Reader(ordinary, qualified, internal);
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            Reader reader = context.getBean(Reader.class);
            check("普通注入取得默认候选，限定名仍允许注入非默认候选",
                    reader.ordinary().style().equals("plain") && reader.qualified().style().equals("report"),
                    List.of(reader.ordinary().style(), reader.qualified().style()));

            Renderer optional = reader.internal().getIfAvailable();
            Renderer byName = context.getBean("internalRenderer", Renderer.class);
            check("禁用自动注入后，限定名也无法选中，但按 Bean 名称仍能获取",
                    optional == null && byName.style().equals("internal"), byName.style());

            var listed = context.getBeansOfType(Renderer.class);
            check("按类型枚举仍能看到三个已注册的 Bean",
                    listed.keySet().equals(Set.of("plainRenderer", "reportRenderer", "internalRenderer")),
                    listed.keySet());
        }
    }
}
