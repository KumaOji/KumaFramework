package com.kuma.cloud.lab.spring.ioc;

import com.kuma.cloud.lab.spring.config.SpringLabConfiguration;
import com.kuma.cloud.lab.spring.domain.event.LabUserRegisteredEvent;
import com.kuma.cloud.lab.spring.lifecycle.PrototypeCounter;
import com.kuma.cloud.lab.spring.lifecycle.SingletonLifecycleBean;
import com.kuma.cloud.lab.spring.listener.SpringLabEventListener;
import com.kuma.cloud.lab.spring.support.SpringLabEventHistory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 在小型 Spring 容器中运行项目已有的依赖注入、作用域、生命周期和事件示例。 */
public final class SpringContextLesson {
    private SpringContextLesson() {}

    public static void main(String[] args) {
        SpringLabEventHistory history;
        try (var context = new AnnotationConfigApplicationContext()) {
            // 只注册本课要用的配置和组件。refresh 创建容器中的单例并完成构造器注入。
            context.register(SpringLabConfiguration.class, MessageService.class, PlainMessageRenderer.class,
                    SpringLabEventHistory.class, SpringLabEventListener.class,
                    SingletonLifecycleBean.class, PrototypeCounter.class);
            context.refresh();
            history = context.getBean(SpringLabEventHistory.class);

            // 同一个接口有两个实现。构造器的第一个参数选 @Primary，第二个参数按 @Qualifier 选 Bean。
            MessageService service = context.getBean(MessageService.class);
            String primary = service.renderWithPrimary("hello");
            String plain = service.renderWithPlain("hello");
            check("默认实现输出 JSON，限定名指定纯文本", primary.equals("{\"message\":\"hello\"}")
                    && plain.equals("hello"), List.of(primary, plain));
            check("同一个容器重复查找单例会得到同一实例", service == context.getBean(MessageService.class),
                    service.getClass().getSimpleName());

            // 每次查找 prototype 都创建实例，并执行 @PostConstruct。
            PrototypeCounter first = context.getBean(PrototypeCounter.class);
            PrototypeCounter second = context.getBean(PrototypeCounter.class);
            check("每次查找 prototype 都得到新对象", first != second, history.lifecycleLogs());
            check("初始化回调执行三次", history.lifecycleLogs().stream()
                    .filter(log -> log.endsWith("@PostConstruct")).count() == 3, history.lifecycleLogs());

            // 当前容器使用默认同步事件派发。publishEvent 返回时，监听器已经把事件写入内存记录。
            context.publishEvent(new LabUserRegisteredEvent("Ada", "standalone"));
            List<String> events = history.handledEvents();
            check("监听器收到注册事件", events.size() == 1
                    && events.getFirst().endsWith("username=Ada, source=standalone"), events);
        }

        // 关闭容器会销毁其管理的单例。prototype 的销毁由持有者负责。
        List<String> destroyed = history.lifecycleLogs().stream().filter(log -> log.endsWith("@PreDestroy")).toList();
        check("关闭容器时只有单例的销毁回调执行", destroyed.size() == 1
                && destroyed.getFirst().endsWith("SingletonLifecycleBean @PreDestroy"), destroyed);

        checkDestructionAfterFailure();
    }

    private static void checkDestructionAfterFailure() {
        List<String> events = new ArrayList<>();
        var context = new AnnotationConfigApplicationContext();
        try (context) {
            context.registerBean("client", DisposableBean.class, () -> () -> {
                events.add("client");
                throw new IllegalStateException("模拟 client 销毁失败");
            }, definition -> definition.setDependsOn("storage"));
            context.registerBean("storage", DisposableBean.class, () -> () -> events.add("storage"));
            context.refresh();
            check("容器关闭前没有执行销毁回调", events.isEmpty(), events);
        }
        check("client 销毁失败后继续销毁其依赖 storage，容器关闭正常返回",
                !context.isActive() && events.equals(List.of("client", "storage")), events);
    }
}
