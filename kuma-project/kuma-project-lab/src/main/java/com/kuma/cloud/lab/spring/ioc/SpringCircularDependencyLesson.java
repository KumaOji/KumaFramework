package com.kuma.cloud.lab.spring.ioc;

import org.springframework.beans.factory.BeanCreationException;
import org.springframework.beans.factory.BeanCurrentlyInCreationException;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 在隔离容器中复现构造器依赖环，并用单向依赖修正。 */
public final class SpringCircularDependencyLesson {
    private SpringCircularDependencyLesson() {}

    record CircularCatalog(CircularPresenter presenter) {}
    record CircularPresenter(CircularCatalog catalog) {}

    static final class Catalog {
        String title() {
            return "Spring 容器";
        }
    }

    static final class TitleFormatter {
        String format(String title) {
            return "[" + title + "]";
        }
    }

    record CatalogPresenter(Catalog catalog, TitleFormatter formatter) {
        String describe() {
            return formatter.format(catalog.title());
        }
    }

    public static void main(String[] args) {
        try (var invalid = new AnnotationConfigApplicationContext()) {
            invalid.register(CircularCatalog.class, CircularPresenter.class);
            // 两个 Bean 都要求对方先构造。刷新上下文时默认创建单例，因此会在启动阶段暴露依赖环。
            try {
                invalid.refresh();
                throw new IllegalStateException("构造器循环依赖应导致容器启动失败");
            } catch (BeanCreationException expected) {
                Throwable cause = expected.getMostSpecificCause();
                check("启动异常的底层原因是某个依赖 Bean 仍在创建中",
                        cause instanceof BeanCurrentlyInCreationException, cause.getClass().getSimpleName());
            }
        }

        // 将展示工作拆成单向依赖。Catalog 负责提供数据，格式化器只处理传入的文本。
        try (var fixed = new AnnotationConfigApplicationContext(Catalog.class, TitleFormatter.class, CatalogPresenter.class)) {
            String text = fixed.getBean(CatalogPresenter.class).describe();
            check("用单向依赖重新组织后，容器启动且服务可以读取并格式化标题",
                    text.equals("[Spring 容器]"), text);
        }
    }
}
