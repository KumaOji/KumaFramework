package com.kuma.cloud.lab.spring.ioc;

import com.kuma.cloud.lab.spring.lifecycle.PrototypeCounter;
import com.kuma.cloud.lab.spring.support.SpringLabEventHistory;
import org.springframework.beans.factory.annotation.Lookup;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 通过容器创建的子类观察方法注入，以及工厂方法提供实例的边界。 */
public final class SpringLookupMethodLesson {
    private SpringLookupMethodLesson() {}

    static class LookupClient {
        PrototypeCounter beginWork() {
            return newCounter();
        }

        @Lookup("prototypeCounter")
        protected PrototypeCounter newCounter() {
            throw new UnsupportedOperationException("原始方法体");
        }
    }

    static class FactoryBeans {
        @Bean
        LookupClient factoryClient() {
            return new LookupClient();
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.register(SpringLabEventHistory.class, PrototypeCounter.class, FactoryBeans.class);
            context.registerBean("lookupClient", LookupClient.class);
            context.refresh();

            var history = context.getBean(SpringLabEventHistory.class);
            var client = context.getBean("lookupClient", LookupClient.class);
            check("启动后单例已创建，原型 Bean 尚未初始化", history.lifecycleLogs().isEmpty(), history.lifecycleLogs());

            // beginWork 内部调用虚方法，运行时会分派到容器生成的重写方法。
            var first = client.beginWork();
            var second = client.beginWork();
            check("同一个单例的两次方法调用各取一个原型实例",
                    client == context.getBean("lookupClient") && client.getClass() != LookupClient.class
                            && first != second && history.lifecycleLogs().size() == 2,
                    List.of(client.getClass().getSuperclass().getSimpleName(), history.lifecycleLogs()));

            // 工厂方法提供的对象已经构造好，调用时会执行原始方法体。
            var supplied = context.getBean("factoryClient", LookupClient.class);
            try {
                supplied.beginWork();
                throw new IllegalStateException("应执行原始方法体");
            } catch (UnsupportedOperationException original) {
                check("@Bean 返回的实例执行原始方法体，未创建新的原型实例",
                        supplied.getClass() == LookupClient.class && "原始方法体".equals(original.getMessage())
                                && history.lifecycleLogs().size() == 2,
                        original.getMessage());
            }
        }
    }
}
