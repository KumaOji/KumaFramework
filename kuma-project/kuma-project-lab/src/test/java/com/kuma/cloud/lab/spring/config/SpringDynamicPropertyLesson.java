package com.kuma.cloud.lab.spring.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestContextManager;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 通过 Spring TestContext 验证动态属性的求值时机与覆盖顺序。 */
public final class SpringDynamicPropertyLesson {
    private static final String ENDPOINT = "kuma.lab.dynamic.endpoint";
    private static final String FIXED = "kuma.lab.dynamic.mode";

    private SpringDynamicPropertyLesson() {}

    public static void main(String[] args) {
        Fixture.ENDPOINT_VALUE.set("runtime-east");
        Fixture.LOOKUPS.set(0);
        var testContext = new TestContextManager(Fixture.class).getTestContext();
        try {
            var environment = testContext.getApplicationContext().getEnvironment();
            check("上下文可以启动，尚未读取的动态属性仍未调用供应函数",
                    Fixture.LOOKUPS.get() == 0 && "fixture".equals(environment.getProperty(FIXED)),
                    Fixture.LOOKUPS.get());

            String first = environment.getProperty(ENDPOINT);
            check("读取属性时动态值覆盖静态测试属性",
                    "runtime-east".equals(first) && Fixture.LOOKUPS.get() == 1, first);

            Fixture.ENDPOINT_VALUE.set("runtime-west");
            String second = environment.getProperty(ENDPOINT);
            check("再次从 Environment 解析时会重新调用供应函数",
                    "runtime-west".equals(second) && Fixture.LOOKUPS.get() == 2, List.of(first, second));
        } finally {
            testContext.markApplicationContextDirty(DirtiesContext.HierarchyMode.CURRENT_LEVEL);
        }
    }

    @ContextConfiguration(classes = LessonConfig.class)
    @TestPropertySource(properties = {ENDPOINT + "=static", FIXED + "=fixture"})
    static class Fixture {
        private static final AtomicReference<String> ENDPOINT_VALUE = new AtomicReference<>();
        private static final AtomicInteger LOOKUPS = new AtomicInteger();

        @DynamicPropertySource
        static void register(DynamicPropertyRegistry registry) {
            registry.add(ENDPOINT, () -> {
                LOOKUPS.incrementAndGet();
                return ENDPOINT_VALUE.get();
            });
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class LessonConfig {}
}
