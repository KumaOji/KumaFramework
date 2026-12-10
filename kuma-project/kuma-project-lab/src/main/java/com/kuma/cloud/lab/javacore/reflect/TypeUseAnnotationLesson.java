package com.kuma.cloud.lab.javacore.reflect;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.AnnotatedParameterizedType;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 区分声明注解、泛型容器上的类型注解和元素类型的注解。 */
public final class TypeUseAnnotationLesson {
    private TypeUseAnnotationLesson() {}

    @Target(ElementType.FIELD)
    @Retention(RetentionPolicy.RUNTIME)
    private @interface InputField {}

    @Target(ElementType.TYPE_USE)
    @Retention(RetentionPolicy.RUNTIME)
    private @interface Label {
        String value();
    }

    private static final class ReadingPlan {
        @InputField
        private @Label("容器") List<@Label("页数") Integer> chapters = List.of(12, 23);
    }

    public static void main(String[] args) throws NoSuchFieldException {
        var field = ReadingPlan.class.getDeclaredField("chapters");
        // 声明注解挂在 Field 上。TYPE_USE 描述字段的类型用法，需通过 getAnnotatedType 查看。
        var container = (AnnotatedParameterizedType) field.getAnnotatedType();
        Label containerLabel = container.getAnnotation(Label.class);
        check("Field 读取声明注解，容器的 AnnotatedType 才读取到容器标签",
                field.isAnnotationPresent(InputField.class) && !field.isAnnotationPresent(Label.class)
                        && containerLabel != null && "容器".equals(containerLabel.value()), containerLabel);

        var element = container.getAnnotatedActualTypeArguments()[0];
        Label elementLabel = element.getAnnotation(Label.class);
        // 只读取 getGenericType 可以识别 List<Integer>，要知道哪个 Integer 标了页数，还需读取注解化签名。
        check("泛型参数有独立标签，其 Java 类型仍是 Integer",
                element.getType() == Integer.class && elementLabel != null && "页数".equals(elementLabel.value()),
                element);
    }
}
