package com.kuma.cloud.lab.spring.ioc;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Lazy;

import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照延迟 Bean 的直接依赖解析与 ObjectProvider 使用时解析。 */
public final class SpringLazyBeanLesson {
    private SpringLazyBeanLesson() {}

    @Lazy
    static final class SearchIndex {
        SearchIndex(AtomicInteger creations) {
            creations.incrementAndGet();
        }
    }

    record DirectClient(SearchIndex index) {}
    record DeferredClient(ObjectProvider<SearchIndex> indexes) {}

    public static void main(String[] args) {
        var eagerCreations = new AtomicInteger();
        try (var context = newContext(eagerCreations)) {
            context.register(DirectClient.class);
            context.refresh();
            // 具体索引是非懒客户端的构造参数。即使索引自己标记了 @Lazy，启动仍要解析这个依赖。
            var client = context.getBean(DirectClient.class);
            check("非延迟 Bean 的直接依赖在 refresh 时已经构造",
                    eagerCreations.get() == 1 && client.index() == context.getBean(SearchIndex.class), eagerCreations.get());
        }

        var deferredCreations = new AtomicInteger();
        try (var context = newContext(deferredCreations)) {
            context.register(DeferredClient.class);
            context.refresh();
            var client = context.getBean(DeferredClient.class);
            check("客户端已创建，索引仍尚未构造", deferredCreations.get() == 0, deferredCreations.get());

            // ObjectProvider 延迟的是查找。SearchIndex 默认仍是单例，后续查找会得到同一个实例。
            SearchIndex first = client.indexes().getObject();
            SearchIndex second = client.indexes().getObject();
            check("第一次调用 provider 构造索引，第二次复用单例",
                    deferredCreations.get() == 1 && first == second, deferredCreations.get());
        }
    }

    private static AnnotationConfigApplicationContext newContext(AtomicInteger creations) {
        var context = new AnnotationConfigApplicationContext();
        context.registerBean(AtomicInteger.class, () -> creations);
        context.register(SearchIndex.class);
        return context;
    }
}
