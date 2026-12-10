package com.kuma.cloud.lab.spring.ioc;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Fallback;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较默认单值注入、显式限定名及多值注入中的 @Fallback 候选。 */
public final class SpringFallbackBeanLesson {
    private SpringFallbackBeanLesson() {}

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LocalConfig.class, Client.class)) {
            Client client = context.getBean(Client.class);
            check("只有一个备用候选时，默认注入得到该实例",
                    client.selected() == client.local(), client.selected().name());
        }

        try (var context = new AnnotationConfigApplicationContext(LocalConfig.class, RegularConfig.class, Client.class)) {
            Client client = context.getBean(Client.class);
            check("普通候选优先，限定名仍可取得备用实例",
                    "regular".equals(client.selected().name()) && "local".equals(client.local().name()),
                    client.selected().name() + " / " + client.local().name());
            var names = client.all().stream().map(Index::name).sorted().toList();
            check("集合注入仍包含普通候选和备用候选", names.equals(List.of("local", "regular")), names);
        }

        try (var context = new AnnotationConfigApplicationContext(LocalConfig.class, OtherFallbackConfig.class)) {
            ObjectProvider<Index> indexes = context.getBeanProvider(Index.class);
            var names = indexes.stream().map(Index::name).sorted().toList();
            check("同为备用候选时，getIfUnique 无法选出唯一实例",
                    indexes.getIfUnique() == null && names.equals(List.of("local", "offline")), names);
        }
    }

    record Index(String name) {}

    record Client(Index selected, @Qualifier("localIndex") Index local, List<Index> all) {}

    @Configuration(proxyBeanMethods = false)
    static class LocalConfig {
        @Bean
        @Fallback
        Index localIndex() {
            return new Index("local");
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class RegularConfig {
        @Bean
        Index regularIndex() {
            return new Index("regular");
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class OtherFallbackConfig {
        @Bean
        @Fallback
        Index offlineIndex() {
            return new Index("offline");
        }
    }
}
