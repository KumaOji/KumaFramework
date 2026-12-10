package com.kuma.cloud.lab.spring.ioc;

import org.springframework.beans.factory.FactoryBean;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 区分 Spring FactoryBean 本身和它暴露的产品。 */
public final class SpringFactoryBeanLesson {
    private SpringFactoryBeanLesson() {}

    record Ticket(String label, int sequence) {}

    static final class TicketFactory implements FactoryBean<Ticket> {
        private final String label;
        private final Ticket singleton;
        private int requests;

        TicketFactory(String label, boolean shared) {
            this.label = label;
            this.singleton = shared ? new Ticket(label, 1) : null;
        }

        @Override
        public Ticket getObject() {
            requests++;
            return singleton != null ? singleton : new Ticket(label, requests);
        }

        @Override
        public Class<Ticket> getObjectType() {
            // Spring 可以据此按 Ticket 类型查找产品。
            return Ticket.class;
        }

        @Override
        public boolean isSingleton() {
            return singleton != null;
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean("sharedTicket", TicketFactory.class, () -> new TicketFactory("shared", true));
            context.registerBean("newTicket", TicketFactory.class, () -> new TicketFactory("fresh", false));
            context.refresh();

            // 同一名字有两个查询入口。普通查找交出 Ticket，& 前缀交出 TicketFactory。
            TicketFactory sharedFactory = context.getBean("&sharedTicket", TicketFactory.class);
            TicketFactory freshFactory = context.getBean("&newTicket", TicketFactory.class);
            var names = Set.of(context.getBeanNamesForType(Ticket.class));
            check("按产品类型能找到两种定义，查名称时尚未向工厂取产品",
                    names.equals(Set.of("sharedTicket", "newTicket")) && sharedFactory.requests == 0
                            && freshFactory.requests == 0, names);

            Ticket first = context.getBean("sharedTicket", Ticket.class);
            Ticket same = context.getBean("sharedTicket", Ticket.class);
            check("单例产品从容器缓存中返回，工厂只提供一次",
                    first == same && sharedFactory.requests == 1, sharedFactory.requests);

            Ticket next = context.getBean("newTicket", Ticket.class);
            Ticket after = context.getBean("newTicket", Ticket.class);
            // 工厂 Bean 自身依旧是单例。产品是否共享由 FactoryBean 的契约决定。
            check("工厂始终是同一个 Bean，但非单例产品每次取得新对象",
                    freshFactory == context.getBean("&newTicket", TicketFactory.class)
                            && next != after && next.sequence() == 1 && after.sequence() == 2,
                    next.sequence() + " / " + after.sequence());
        }
    }
}
