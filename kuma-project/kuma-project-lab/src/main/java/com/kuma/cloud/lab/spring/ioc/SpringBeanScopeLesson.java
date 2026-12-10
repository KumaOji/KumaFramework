package com.kuma.cloud.lab.spring.ioc;

import com.kuma.cloud.lab.spring.lifecycle.PrototypeCounter;
import com.kuma.cloud.lab.spring.support.SpringLabEventHistory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较向单例直接注入 prototype 和通过 ObjectProvider 延迟查找。 */
public final class SpringBeanScopeLesson {
    private SpringBeanScopeLesson() {}

    record DirectClient(PrototypeCounter counter) {}

    record ProviderClient(ObjectProvider<PrototypeCounter> counters) {
        PrototypeCounter beginWork() {
            // 每次开始一次工作时才向容器取一个 prototype。在同一次工作中应保存这个对象供后续步骤复用。
            return counters.getObject();
        }
    }

    public static void main(String[] args) {
        SpringLabEventHistory history;
        try (var context = new AnnotationConfigApplicationContext(SpringLabEventHistory.class,
                PrototypeCounter.class, DirectClient.class, ProviderClient.class)) {
            history = context.getBean(SpringLabEventHistory.class);
            check("启动时只创建直接注入的那个 prototype", history.lifecycleLogs().size() == 1,
                    history.lifecycleLogs());

            // DirectClient 是单例。构造器只执行一次，取字段或再次查找单例都会读到同一个 prototype 引用。
            var direct = context.getBean(DirectClient.class);
            var injected = direct.counter();
            var sameCounter = context.getBean(DirectClient.class).counter();
            check("单例中的直接注入引用保持不变", injected == sameCounter, injected.instanceId());

            var provider = context.getBean(ProviderClient.class);
            var first = provider.beginWork();
            var second = provider.beginWork();
            check("两次 provider 查找创建独立实例并执行初始化", first != second && first != injected
                    && second != injected && history.lifecycleLogs().size() == 3, history.lifecycleLogs());

            // 有释放需求的 prototype 由使用者负责销毁。传入 Bean 名称和实例，让工厂应用其生命周期回调。
            context.getBeanFactory().destroyBean("prototypeCounter", first);
            List<String> destroyed = destructionLogs(history);
            check("显式销毁第一个 prototype 会执行它的 @PreDestroy",
                    destroyed.size() == 1 && destroyed.getFirst().endsWith("PrototypeCounter@" + first.instanceId() + " @PreDestroy"),
                    destroyed);
        }
        check("容器关闭后不会为其余 prototype 补调销毁回调",
                destructionLogs(history).size() == 1, destructionLogs(history));
    }

    private static List<String> destructionLogs(SpringLabEventHistory history) {
        return history.lifecycleLogs().stream().filter(log -> log.endsWith("@PreDestroy")).toList();
    }
}
