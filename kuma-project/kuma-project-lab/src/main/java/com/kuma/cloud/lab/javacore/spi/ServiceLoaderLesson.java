package com.kuma.cloud.lab.javacore.spi;

import java.util.Locale;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.stream.Collectors;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 classpath 下的 META-INF/services 注册并延迟加载 Java SPI 实现。 */
public final class ServiceLoaderLesson {
    private static int created;

    private ServiceLoaderLesson() {}

    public interface TitleFormatter {
        String format(String title);
    }

    public static final class UppercaseFormatter implements TitleFormatter {
        public UppercaseFormatter() {
            created++;
        }

        @Override
        public String format(String title) {
            // Locale.ROOT 固定通用大小写规则，输出不随运行机器的区域设置改变。
            return title.toUpperCase(Locale.ROOT);
        }
    }

    public static final class BracketFormatter implements TitleFormatter {
        public BracketFormatter() {
            created++;
        }

        @Override
        public String format(String title) {
            return "[" + title + "]";
        }
    }

    public static void main(String[] args) {
        // 只查找配置文件中注册的实现。仅实现接口、却忘记把类名写入文件的提供者不会被发现。
        ServiceLoader<TitleFormatter> loader = ServiceLoader.load(TitleFormatter.class);
        var providers = loader.stream().toList();
        Set<Class<? extends TitleFormatter>> types = providers.stream().map(ServiceLoader.Provider::type)
                .collect(Collectors.toSet());
        check("能看到两个提供者类型，此时尚未构造实例",
                types.equals(Set.of(UppercaseFormatter.class, BracketFormatter.class)) && created == 0,
                types.stream().map(Class::getSimpleName).sorted().toList());

        // Provider.get 才构造选中的实现。按类型选择避免依赖配置文件的声明顺序。
        TitleFormatter selected = providers.stream().filter(provider -> provider.type() == UppercaseFormatter.class)
                .findFirst().orElseThrow().get();
        String result = selected.format("Java");
        check("只创建选中的提供者并格式化标题", created == 1 && result.equals("JAVA"), result + " / " + created);
    }
}
