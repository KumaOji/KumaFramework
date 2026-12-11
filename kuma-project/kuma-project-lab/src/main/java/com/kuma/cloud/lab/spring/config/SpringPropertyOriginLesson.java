package com.kuma.cloud.lab.spring.config;

import org.springframework.boot.context.properties.bind.AbstractBindHandler;
import org.springframework.boot.context.properties.bind.BindContext;
import org.springframework.boot.context.properties.bind.BindException;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertyName;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.PropertiesPropertySourceLoader;
import org.springframework.boot.origin.Origin;
import org.springframework.boot.origin.PropertySourceOrigin;
import org.springframework.boot.origin.TextResourceOrigin;
import org.springframework.core.env.PropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.ByteArrayResource;

import java.io.IOException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;

/** 在两个 .properties 来源之间绑定值，并追踪实际使用的文件和行号。 */
public final class SpringPropertyOriginLesson {
    private static final String PREFIX = "lesson.export";
    private static final String TIMEOUT = PREFIX + ".timeout";
    private static final String ATTEMPTS = PREFIX + ".max-attempts";
    private static final String SHARED_TIMEOUT = "lesson.shared.timeout";

    private SpringPropertyOriginLesson() {}

    public record ExportSettings(Duration timeout, int maxAttempts) {}

    public static void main(String[] args) throws IOException {
        var environment = new StandardEnvironment();
        var sources = environment.getPropertySources();
        sources.remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        sources.remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        sources.addLast(load("defaults.properties", """
                lesson.export.timeout=3s
                lesson.export.max-attempts=4
                lesson.shared.timeout=900ms
                """));
        sources.addFirst(load("local.properties", """
                # 此文件仅覆盖超时
                lesson.export.timeout=750ms
                """));

        var origins = new HashMap<String, Origin>();
        var recordOrigin = new AbstractBindHandler() {
            @Override
            public Object onSuccess(ConfigurationPropertyName name, Bindable<?> target, BindContext context, Object result) {
                var property = context.getConfigurationProperty();
                if (property != null && name.equals(property.getName())) {
                    origins.put(name.toString(), property.getOrigin());
                }
                return result;
            }
        };
        var settings = Binder.get(environment).bind(PREFIX, Bindable.of(ExportSettings.class), recordOrigin).get();
        check("超时采用覆盖值，重试次数沿用默认值，分别记录实际来源",
                settings.equals(new ExportSettings(Duration.ofMillis(750), 4))
                        && fromLine(origins.get(TIMEOUT), "local.properties", 2)
                        && fromLine(origins.get(ATTEMPTS), "defaults.properties", 2),
                List.of(settings, origins));

        sources.replace("local.properties", load("local.properties", """
                # 此文件声明超时从共享配置取值
                lesson.export.timeout=${lesson.shared.timeout}
                """));
        origins.clear();
        var referencedSettings = Binder.get(environment).bind(PREFIX, Bindable.of(ExportSettings.class), recordOrigin).get();
        Origin declaration = origins.get(TIMEOUT);
        Origin referenced = findOrigin(environment, ConfigurationPropertyName.of(SHARED_TIMEOUT));
        check("占位符解析后，绑定来源仍指向声明行，引用值可按自己的键追踪",
                referencedSettings.equals(new ExportSettings(Duration.ofMillis(900), 4))
                        && fromLine(declaration, "local.properties", 2)
                        && fromLine(referenced, "defaults.properties", 3),
                referencedSettings + " / " + declaration + " -> " + referenced);

        sources.replace("local.properties", load("local.properties", """
                # 模拟编辑后保存的错误值
                lesson.export.timeout=soon
                """));
        try {
            // 单独绑定超时键，让转换异常明确指出该键。
            Binder.get(environment).bind(TIMEOUT, Duration.class);
            throw new IllegalStateException("格式错误的覆盖项应导致绑定失败");
        } catch (BindException failure) {
            Origin origin = failure.getOrigin();
            if (origin == null) {
                // 转换异常可能没有携带来源。用异常中的键按绑定采用的优先级查找配置源。
                origin = findOrigin(environment, failure.getName());
            }
            check("用绑定异常中的键定位包含非法值的文件和行号",
                    failure.getName().toString().equals(TIMEOUT)
                            && fromLine(origin, "local.properties", 2),
                    List.of(failure.getName(), String.valueOf(origin)));
        }
    }

    private static Origin findOrigin(StandardEnvironment environment, ConfigurationPropertyName name) {
        for (var source : ConfigurationPropertySources.get(environment)) {
            var property = source.getConfigurationProperty(name);
            if (property != null) {
                return property.getOrigin();
            }
        }
        return null;
    }

    private static PropertySource<?> load(String name, String text) throws IOException {
        var resource = new ByteArrayResource(text.getBytes(UTF_8), name);
        return new PropertiesPropertySourceLoader().load(name, resource).getFirst();
    }

    private static boolean fromLine(Origin origin, String source, int lineNumber) {
        // 通过 Environment 查到的来源可能额外带有 PropertySource 信息，文本位置在它包装的来源中。
        Origin location = origin instanceof PropertySourceOrigin propertySource ? propertySource.getOrigin() : origin;
        return location instanceof TextResourceOrigin text
                && text.getResource().getDescription().contains(source)
                && text.getLocation().getLine() + 1 == lineNumber;
    }
}
