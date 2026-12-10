package com.kuma.cloud.lab.spring.config;

import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.MapConfigurationPropertySource;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 使用 Spring Boot Binder 观察类型转换、配置优先级和绑定失败。 */
public final class SpringConfigurationBindingLesson {
    private static final String PREFIX = "lesson.client";
    private static final String TIMEOUT_KEY = PREFIX + ".request-timeout";

    private SpringConfigurationBindingLesson() {}

    public record ClientSettings(Duration requestTimeout, int maxAttempts, List<String> regions) {}

    public static void main(String[] args) {
        // Binder 依次读取配置源，同名键使用优先级较高的值。这里用内存数据固定优先级和输入。
        var defaults = new MapConfigurationPropertySource(Map.of(
                TIMEOUT_KEY, "2s", PREFIX + ".max-attempts", "3", PREFIX + ".regions", "hk,sg"));
        var overrides = new MapConfigurationPropertySource(Map.of(TIMEOUT_KEY, "750ms"));
        ClientSettings settings = new Binder(overrides, defaults).bind(PREFIX, ClientSettings.class).get();

        // 带连字符的配置键可以绑定到驼峰组件。Binder 同时转换 Duration、int 和 List<String>。
        check("高优先级覆盖超时，其余配置沿用默认值", settings.requestTimeout().equals(Duration.ofMillis(750))
                && settings.maxAttempts() == 3 && settings.regions().equals(List.of("hk", "sg")), settings);

        // 高优先级配置存在但格式错误时，Binder 会抛出 BindException。低优先级的合法值无法兜底。
        var invalid = new MapConfigurationPropertySource(Map.of(TIMEOUT_KEY, "soon"));
        try {
            new Binder(invalid, defaults).bind(PREFIX, ClientSettings.class);
            throw new IllegalStateException("错误的超时格式应该导致绑定失败");
        } catch (BindException expected) {
            check("绑定异常指出无法转换的配置键",
                    expected.getName().toString().equals(TIMEOUT_KEY), expected.getName());
        }
    }
}
