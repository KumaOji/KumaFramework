package com.kuma.cloud.lab.spring.validation;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.groups.Default;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.validation.annotation.Validated;
import org.springframework.validation.beanvalidation.MethodValidationPostProcessor;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 Spring 服务层的默认校验组、发布校验组和代理边界。 */
public final class SpringMethodValidationLesson {
    private SpringMethodValidationLesson() {}

    // 发布要求同时保留 Default 组的约束，所以 Publish 继承 Default。
    public interface Publish extends Default {}

    public record Draft(@NotBlank String title, @NotBlank(groups = Publish.class) String author) {}

    @Validated
    public static class Catalog {
        private final List<String> changes = new ArrayList<>();

        public void saveDraft(@Valid Draft draft) {
            changes.add("draft:" + draft.title());
        }

        @Validated(Publish.class)
        public void publish(@Valid Draft draft) {
            // @Valid 让方法校验继续检查 Draft 组件。只有满足选中组的约束，才执行这里的业务操作。
            changes.add("published:" + draft.title());
        }

        public List<String> changes() {
            return List.copyOf(changes);
        }
    }

    public static void main(String[] args) {
        try (var factory = Validation.buildDefaultValidatorFactory();
             var context = new AnnotationConfigApplicationContext()) {
            // 独立容器显式加入方法校验后置处理器。类型上的 @Validated 使目标 Bean 被代理。
            context.registerBean(MethodValidationPostProcessor.class, () -> {
                var validation = new MethodValidationPostProcessor();
                validation.setValidatorFactory(factory);
                return validation;
            });
            context.register(Catalog.class);
            context.refresh();
            Catalog catalog = context.getBean(Catalog.class);

            Draft unnamedAuthor = new Draft("Spring 实验", "");
            catalog.saveDraft(unnamedAuthor);
            expectRejected(catalog, unnamedAuthor, ".author");
            expectRejected(catalog, new Draft("", "Ada"), ".title");
            check("草稿允许暂缺作者，发布校验失败后仍只有草稿",
                    catalog.changes().equals(List.of("draft:Spring 实验")), catalog.changes());

            catalog.publish(new Draft("Spring 实验", "Ada"));
            check("发布要求全部满足后执行服务方法",
                    catalog.changes().equals(List.of("draft:Spring 实验", "published:Spring 实验")), catalog.changes());

            // 反例：直接 new 得到的是普通对象，方法上的注解本身不会执行校验。
            Catalog unmanaged = new Catalog();
            unmanaged.publish(unnamedAuthor);
            check("手动 new 绕过校验代理，无效对象也进入方法体",
                    unmanaged.changes().equals(List.of("published:Spring 实验")), unmanaged.changes());
        }
    }

    private static void expectRejected(Catalog catalog, Draft draft, String fieldSuffix) {
        try {
            catalog.publish(draft);
            throw new IllegalStateException("发布应报告字段错误 " + fieldSuffix);
        } catch (ConstraintViolationException expected) {
            List<String> paths = expected.getConstraintViolations().stream()
                    .map(violation -> violation.getPropertyPath().toString()).toList();
            check("校验失败定位到字段 " + fieldSuffix, paths.size() == 1 && paths.getFirst().endsWith(fieldSuffix), paths);
        }
    }
}
