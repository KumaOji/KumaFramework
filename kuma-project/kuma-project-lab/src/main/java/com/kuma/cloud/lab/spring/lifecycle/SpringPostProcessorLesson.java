package com.kuma.cloud.lab.spring.lifecycle;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照定义修改和实例初始化两个 Spring 容器扩展点。 */
public final class SpringPostProcessorLesson {
    private static final String BEAN_NAME = "lessonMessage";

    private SpringPostProcessorLesson() {}

    static final class LessonMessage implements InitializingBean {
        private final List<String> timeline;
        private String text;

        LessonMessage(List<String> timeline) {
            this.timeline = timeline;
            timeline.add("constructor");
        }

        public void setText(String text) {
            this.text = text;
            timeline.add("property=" + text);
        }

        @Override
        public void afterPropertiesSet() {
            timeline.add("init=" + text);
        }
    }

    private record InstanceTrace(List<String> timeline) implements BeanPostProcessor {
        @Override
        public Object postProcessBeforeInitialization(Object bean, String beanName) {
            if (BEAN_NAME.equals(beanName)) {
                timeline.add("before-init");
            }
            return bean;
        }

        @Override
        public Object postProcessAfterInitialization(Object bean, String beanName) {
            if (BEAN_NAME.equals(beanName)) {
                timeline.add("after-init");
            }
            return bean;
        }
    }

    public static void main(String[] args) {
        List<String> timeline = new ArrayList<>();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(BEAN_NAME, LessonMessage.class, () -> new LessonMessage(timeline),
                    definition -> definition.getPropertyValues().add("text", "default"));

            // 工厂后置处理器操作定义。此处调用 getBean 会过早创建实例，让后续初始化处理器错过它。
            context.addBeanFactoryPostProcessor(factory -> {
                factory.getBeanDefinition(BEAN_NAME).getPropertyValues().add("text", "updated");
                timeline.add("definition");
            });
            // 实例后置处理器接收已构造的对象。它可返回原实例，也可返回包装后的对象。
            context.registerBean(InstanceTrace.class, () -> new InstanceTrace(timeline));
            context.refresh();
            var bean = context.getBean(BEAN_NAME, LessonMessage.class);
            check("先修改定义，再构造、注入属性和初始化实例",
                    timeline.equals(List.of("definition", "constructor", "property=updated",
                            "before-init", "init=updated", "after-init")) && "updated".equals(bean.text), timeline);
        }
    }
}
