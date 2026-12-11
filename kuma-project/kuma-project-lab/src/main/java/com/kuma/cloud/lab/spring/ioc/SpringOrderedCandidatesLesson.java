package com.kuma.cloud.lab.spring.ioc;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.annotation.Order;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用同一组 Bean 对照有序候选与单 Bean 注入。 */
public final class SpringOrderedCandidatesLesson {
    private SpringOrderedCandidatesLesson() {}

    record Rule(String name, Predicate<String> matches) {}

    record Catalog(Rule defaultRule, List<Rule> rules, ObjectProvider<Rule> candidates) {
        String select(String key) {
            return candidates.orderedStream().filter(rule -> rule.matches().test(key))
                    .findFirst().orElseThrow().name();
        }
    }

    static class LessonBeans {
        @Bean
        @Primary
        @Order(100)
        Rule generic() {
            return new Rule("通用规则", key -> true);
        }

        @Bean
        @Order(20)
        Rule archive() {
            return new Rule("归档规则", key -> key.startsWith("archive/"));
        }

        @Bean
        @Order(20)
        Rule mirror() {
            return new Rule("镜像规则", key -> key.startsWith("mirror/"));
        }

        @Bean
        @Order(10)
        Rule featured() {
            return new Rule("精选归档规则", key -> key.startsWith("archive/featured/"));
        }

        @Bean
        Catalog catalog(Rule defaultRule, List<Rule> rules, ObjectProvider<Rule> candidates) {
            return new Catalog(defaultRule, rules, candidates);
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            Catalog catalog = context.getBean(Catalog.class);
            var ordered = catalog.candidates().orderedStream().map(Rule::name).toList();
            var injected = catalog.rules().stream().map(Rule::name).toList();
            check("列表注入和 orderedStream 都按 @Order 排序，并保留两个同优先级候选",
                    hasExpectedOrder(ordered) && hasExpectedOrder(injected),
                    List.of(ordered, injected));

            var selected = List.of(catalog.select("archive/featured/java"), catalog.select("archive/jdbc"),
                    catalog.select("mirror/jdbc"), catalog.select("spring"));
            check("多条规则匹配时使用首条，前面的规则都不匹配才使用通用规则",
                    selected.equals(List.of("精选归档规则", "归档规则", "镜像规则", "通用规则")), selected);

            Rule single = catalog.candidates().getObject();
            check("单 Bean 注入和 getObject 均选择 @Primary，通用规则依然排在列表末尾",
                    single == catalog.defaultRule() && single == catalog.rules().getLast()
                            && single.name().equals("通用规则"),
                    single.name());
        }
    }

    private static boolean hasExpectedOrder(List<String> names) {
        return names.size() == 4 && "精选归档规则".equals(names.getFirst()) && "通用规则".equals(names.getLast())
                && Set.copyOf(names.subList(1, 3)).equals(Set.of("归档规则", "镜像规则"));
    }
}
