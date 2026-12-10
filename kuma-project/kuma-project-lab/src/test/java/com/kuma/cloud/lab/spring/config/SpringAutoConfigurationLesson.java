package com.kuma.cloud.lab.spring.config;

import com.kuma.boot.auditlog.annotation.AuditLog;
import com.kuma.boot.auditlog.aop.AuditLogAspect;
import com.kuma.boot.auditlog.autoconfigure.AuditLogAutoConfiguration;
import com.kuma.boot.auditlog.autoconfigure.properties.AuditLogProperties;
import com.kuma.boot.auditlog.core.AuditLogStore;
import com.kuma.boot.auditlog.core.Slf4jAuditLogStore;
import com.kuma.boot.auditlog.model.AuditLogEntry;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.assertj.AssertableApplicationContext;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 使用真实审计 Starter 观察自动配置、用户 Bean 优先和可选类条件。 */
public final class SpringAutoConfigurationLesson {
    private SpringAutoConfigurationLesson() {}

    public static void main(String[] args) throws IOException {
        String prefix = AuditLogProperties.PREFIX + ".";
        // 每次 run 都创建并关闭独立上下文。统一关闭异步写入，专注观察哪些 Bean 被注册。
        var runner = new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(AuditLogAutoConfiguration.class))
                .withPropertyValues(prefix + "async=false");
        var enabled = runner.withPropertyValues(prefix + "enabled=true");
        enabled.run(context -> {
            requireStarted(context);
            var stores = context.getBeansOfType(AuditLogStore.class);
            check("开关启用时创建默认日志存储和切面", stores.size() == 1
                    && stores.values().iterator().next() instanceof Slf4jAuditLogStore
                    && context.getBeansOfType(AuditLogAspect.class).size() == 1, stores.keySet());
        });

        // 自动配置使用 @ConditionalOnMissingBean。有自定义存储时，不能期待默认实现仍存在。
        List<AuditLogEntry> entries = new ArrayList<>();
        AuditLogStore custom = entries::add;
        enabled.withBean("lessonAuditStore", AuditLogStore.class, () -> custom).run(context -> {
            requireStarted(context);
            var stores = context.getBeansOfType(AuditLogStore.class);
            check("自定义存储占用扩展点，默认存储退让，切面仍存在",
                    stores.size() == 1 && stores.get("lessonAuditStore") == custom
                            && context.getBeansOfType(AuditLogAspect.class).size() == 1, stores.keySet());
        });

        runner.withPropertyValues(prefix + "enabled=false").run(context ->
                requireNoAuditBeans("配置关闭时跳过审计自动配置", context));

        // FilteredClassLoader 模拟缺少可选类。即使开关打开，@ConditionalOnClass 不匹配也会跳过。
        try (var classLoader = new FilteredClassLoader(AuditLog.class)) {
            enabled.withClassLoader(classLoader).run(context ->
                    requireNoAuditBeans("缺少 @AuditLog 类型时跳过审计自动配置", context));
        }
    }

    private static void requireStarted(AssertableApplicationContext context) {
        if (context.getStartupFailure() != null) {
            throw new IllegalStateException("自动配置实验容器启动失败", context.getStartupFailure());
        }
    }

    private static void requireNoAuditBeans(String label, AssertableApplicationContext context) {
        requireStarted(context);
        var stores = context.getBeansOfType(AuditLogStore.class);
        var aspects = context.getBeansOfType(AuditLogAspect.class);
        check(label, stores.isEmpty() && aspects.isEmpty(), "存储 " + stores.size() + " / 切面 " + aspects.size());
    }
}
