package com.kuma.cloud.lab.spring.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.Banner;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.StandardEnvironment;

import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 Boot 启动参数、Runner 和 Environment 的命令行属性。 */
public final class SpringBootArgumentsLesson {
    private static final String MODE = "lesson.mode";

    private SpringBootArgumentsLesson() {}

    static final class Observations {
        private List<String> raw;
        private ApplicationArguments parsed;
        private String mode;
    }

    @Configuration(proxyBeanMethods = false)
    static class LessonConfiguration {
        @Bean
        Observations observations() {
            return new Observations();
        }

        @Bean
        CommandLineRunner rawRunner(Observations observations) {
            return args -> observations.raw = List.of(args);
        }

        @Bean
        ApplicationRunner parsedRunner(Observations observations, Environment environment) {
            return args -> {
                observations.parsed = args;
                observations.mode = environment.getProperty(MODE);
            };
        }
    }

    public static void main(String[] args) {
        String[] cli = {"--lesson.mode=cli", "--topic=Java", "--topic=Spring Boot", "--dry-run", "lesson 25"};
        var normal = launch(true, cli);
        check("CommandLineRunner 接收完整参数；ApplicationRunner 区分重复选项、开关和位置参数",
                normal.raw.equals(List.of(cli)) && normal.parsed.getOptionValues("topic").equals(List.of("Java", "Spring Boot"))
                        && normal.parsed.containsOption("dry-run") && normal.parsed.getOptionValues("dry-run").isEmpty()
                        && normal.parsed.getOptionValues("missing") == null
                        && normal.parsed.getNonOptionArgs().equals(List.of("lesson 25")),
                List.of(normal.raw, normal.parsed.getOptionValues("topic"), normal.parsed.getNonOptionArgs()));

        var withoutProperties = launch(false, cli);
        check("关闭命令行属性源会恢复默认配置，Runner 仍收到同一批启动参数",
                normal.mode.equals("cli") && withoutProperties.mode.equals("default")
                        && withoutProperties.raw.equals(normal.raw)
                        && withoutProperties.parsed.getOptionValues(MODE).equals(List.of("cli")),
                List.of(normal.mode, withoutProperties.mode, withoutProperties.parsed.getOptionValues(MODE)));
    }

    private static Observations launch(boolean commandLineProperties, String[] arguments) {
        var app = new SpringApplication(LessonConfiguration.class);
        app.setWebApplicationType(WebApplicationType.NONE);
        app.setBannerMode(Banner.Mode.OFF);
        app.setLogStartupInfo(false);
        app.setRegisterShutdownHook(false);
        app.setAddCommandLineProperties(commandLineProperties);
        // 保留 SpringApplication 的 Runner 和参数处理，只使用本实验提供的环境及配置类。
        app.setListeners(List.of());
        app.setInitializers(List.of());

        var environment = new StandardEnvironment();
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
        environment.getPropertySources().remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
        app.setEnvironment(environment);
        app.setDefaultProperties(Map.of(MODE, "default"));
        try (var context = app.run(arguments)) {
            return context.getBean(Observations.class);
        }
    }
}
