package com.kuma.cloud.lab.spring.config;

import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 Spring Boot 绑定多个配置源时的 List 替换和 Map 合并。 */
public final class SpringCollectionBindingLesson {
    private static final String PREFIX = "lesson.catalog";

    private SpringCollectionBindingLesson() {}

    public static void main(String[] args) {
        var defaults = new MapConfigurationPropertySource(Map.of(
                PREFIX + ".topics[0]", "java",
                PREFIX + ".topics[1]", "spring",
                PREFIX + ".endpoints.catalog.region", "hk",
                PREFIX + ".endpoints.catalog.timeout", "2s",
                PREFIX + ".endpoints.audit.region", "sg",
                PREFIX + ".endpoints.audit.timeout", "5s"));
        var overrides = new MapConfigurationPropertySource(Map.of(
                PREFIX + ".topics[0]", "jdbc",
                PREFIX + ".endpoints.catalog.timeout", "750ms",
                PREFIX + ".endpoints.metrics.region", "tw",
                PREFIX + ".endpoints.metrics.timeout", "1s"));

        var base = new Binder(defaults).bind(PREFIX, Settings.class).get();
        var merged = new Binder(overrides, defaults).bind(PREFIX, Settings.class).get();
        check("高优先级列表整体替换默认列表，低优先级第二项不会保留",
                base.topics().equals(List.of("java", "spring")) && merged.topics().equals(List.of("jdbc")),
                List.of(base.topics(), merged.topics()));

        var expected = Map.of(
                "catalog", new Endpoint("hk", Duration.ofMillis(750)),
                "audit", new Endpoint("sg", Duration.ofSeconds(5)),
                "metrics", new Endpoint("tw", Duration.ofSeconds(1)));
        check("Map 保留低优先级的其他键，并合并同键下尚未覆盖的字段",
                merged.endpoints().equals(expected), merged.endpoints());
    }

    public record Settings(List<String> topics, Map<String, Endpoint> endpoints) {}

    public record Endpoint(String region, Duration timeout) {}
}
