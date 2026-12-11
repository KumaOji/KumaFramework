package com.kuma.cloud.lab.spring.config;

import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.bind.UnboundConfigurationPropertiesException;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照多个配置源的集合绑定规则，并观察列表索引与 Map 键的解释。 */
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

        checkSparseOverride(defaults);
        checkMapKeys();
    }

    private static void checkSparseOverride(MapConfigurationPropertySource defaults) {
        String secondTopic = PREFIX + ".topics[1]";
        var overrides = new MapConfigurationPropertySource(Map.of(secondTopic, "jdbc"));
        try {
            new Binder(overrides, defaults).bind(PREFIX + ".topics", Bindable.listOf(String.class));
            throw new AssertionError("缺少索引 0 的覆盖列表应绑定失败");
        } catch (BindException failure) {
            check("只覆盖索引 1 会失败，默认列表的索引 0 不会补入",
                    failure.getCause() instanceof UnboundConfigurationPropertiesException unbound
                            && unbound.getUnboundProperties().size() == 1
                            && secondTopic.equals(unbound.getUnboundProperties().iterator().next().getName().toString()),
                    failure.getCause());
        }
    }

    private static void checkMapKeys() {
        String aliases = PREFIX + ".aliases";
        var source = new MapConfigurationPropertySource(Map.of(
                aliases + ".api.v1", "旧版",
                aliases + "[api.v2]", "新版",
                aliases + "[/health]", "保留斜杠",
                aliases + "./status", "去掉斜杠"));
        var binder = new Binder(source);
        var scalar = binder.bind(aliases, Bindable.mapOf(String.class, String.class)).get();
        check("绑定 Map<String, String> 时，点号保留在键中，方括号可保留斜杠",
                scalar.equals(Map.of("api.v1", "旧版", "api.v2", "新版", "/health", "保留斜杠", "status", "去掉斜杠")),
                scalar);

        var structured = binder.bind(aliases, Bindable.mapOf(String.class, Object.class)).get();
        check("绑定 Map<String, Object> 时，无方括号的点号展开为嵌套 Map",
                structured.equals(Map.of("api", Map.of("v1", "旧版"), "api.v2", "新版", "/health", "保留斜杠",
                        "status", "去掉斜杠")), structured);
    }

    public record Settings(List<String> topics, Map<String, Endpoint> endpoints) {}

    public record Endpoint(String region, Duration timeout) {}
}
