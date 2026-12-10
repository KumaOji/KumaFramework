package com.kuma.cloud.lab.spring.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.boot.context.properties.bind.validation.BindValidationException;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 在真实 Boot 属性 Bean 注册过程中观察构造器绑定、默认值与嵌套校验。 */
public final class SpringBootPropertiesLesson {
    private SpringBootPropertiesLesson() {}

    @Validated
    @ConfigurationProperties("lesson.client")
    public record Settings(@DefaultValue("2s") Duration requestTimeout, @Valid @DefaultValue Retry retry) {}

    public record Retry(@Min(1) @DefaultValue("3") int attempts) {}

    @EnableConfigurationProperties(Settings.class)
    static class LessonBeans {}

    public static void main(String[] args) {
        var runner = new ApplicationContextRunner().withUserConfiguration(LessonBeans.class);
        runner.run(context -> {
            Settings settings = context.getBean(Settings.class);
            // 空的 @DefaultValue 令未配置的嵌套对象也被创建，并应用其组件默认值。
            check("未填写属性时，超时为 2 秒，重试次数默认为 3",
                    settings.requestTimeout().equals(Duration.ofSeconds(2)) && settings.retry().attempts() == 3, settings);
        });
        runner.withPropertyValues("lesson.client.request-timeout=750ms").run(context -> {
            Settings settings = context.getBean(Settings.class);
            check("只覆盖超时字段时，嵌套默认值仍有效",
                    settings.requestTimeout().equals(Duration.ofMillis(750)) && settings.retry().attempts() == 3, settings);
        });
        runner.withPropertyValues("lesson.client.retry.attempts=0").run(context -> {
            // 0 可以转换成 int，但不符合业务约束。@Valid 将检查级联到 Retry，在容器启动时发现异常。
            Throwable failure = context.getStartupFailure();
            if (failure == null) {
                throw new IllegalStateException("需要拒绝无效重试次数");
            }
            Throwable root = NestedExceptionUtils.getMostSpecificCause(failure);
            check("嵌套校验失败指向 retry.attempts",
                    root instanceof BindValidationException validation && validation.getValidationErrors().getAllErrors().stream()
                            .anyMatch(error -> error instanceof FieldError field && "retry.attempts".equals(field.getField())),
                    root.getMessage());
        });
    }
}
