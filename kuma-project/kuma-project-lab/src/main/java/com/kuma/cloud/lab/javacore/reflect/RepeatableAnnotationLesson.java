package com.kuma.cloud.lab.javacore.reflect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Arrays;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察可重复注解的容器，以及类和接口上的继承规则。 */
public final class RepeatableAnnotationLesson {
    private RepeatableAnnotationLesson() {}

    @Inherited
    @Repeatable(Topics.class)
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    private @interface Topic {
        String value();
    }

    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    private @interface Topics {
        Topic[] value();
    }

    @Topic("类加载")
    @Topic("JVM")
    private static class BaseLesson {}

    private static class InheritedLesson extends BaseLesson {}

    @Topic("Spring")
    private static class DeclaredLesson extends BaseLesson {}

    @Topic("接口")
    private interface TaggedLesson {}

    private static class InterfaceLesson implements TaggedLesson {}

    public static void main(String[] args) {
        List<String> base = names(BaseLesson.class.getDeclaredAnnotationsByType(Topic.class));
        // 重复声明存放在容器里。按注解类型读取的批量方法会展开容器并保留声明顺序。
        check("声明中存在 Topics 容器，按 Topic 批量查找得到两条注解",
                BaseLesson.class.getDeclaredAnnotation(Topic.class) == null
                        && BaseLesson.class.isAnnotationPresent(Topics.class)
                        && base.equals(List.of("类加载", "JVM")), base);

        List<String> inherited = names(InheritedLesson.class.getAnnotationsByType(Topic.class));
        check("没有本地声明的子类可以读取父类注解",
                InheritedLesson.class.getDeclaredAnnotationsByType(Topic.class).length == 0
                        && inherited.equals(base), inherited);

        List<String> declared = names(DeclaredLesson.class.getAnnotationsByType(Topic.class));
        check("子类声明自己的 Topic 后，批量查找只返回子类声明",
                declared.equals(List.of("Spring")), declared);

        List<String> fromInterface = names(InterfaceLesson.class.getAnnotationsByType(Topic.class));
        check("接口上的 Topic 留在接口，接口实现类没有继承它",
                fromInterface.isEmpty() && names(TaggedLesson.class.getAnnotationsByType(Topic.class))
                        .equals(List.of("接口")), fromInterface);
    }

    private static List<String> names(Topic[] topics) {
        return Arrays.stream(topics).map(Topic::value).toList();
    }
}
