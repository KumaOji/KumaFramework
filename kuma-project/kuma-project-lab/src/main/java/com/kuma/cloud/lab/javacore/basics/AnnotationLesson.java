package com.kuma.cloud.lab.javacore.basics;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 声明自定义注解，并通过反射读取方法上的元数据。 */
public final class AnnotationLesson {
    private AnnotationLesson() {}

    // Target 限定注解可标注的位置。RUNTIME 让反射能在程序运行时读取该注解。
    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    private @interface Topic {
        String value();

        int order() default 1;
    }

    // 只提供 value 时可以省略 value =。order 仍使用注解里定义的默认值。
    @Topic("Java 语法")
    private static String sampleLesson(String name) {
        if (name.isBlank()) {
            throw new IllegalArgumentException("姓名不能为空");
        }
        return "你好，" + name;
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        run();
    }

    static void run() throws ReflectiveOperationException {
        System.out.println("--- 注解：声明、标注、默认值和运行时读取 ---");
        // 这里读取方法的元数据。getDeclaredMethod 可以找到本类声明的 private 方法。
        var method = AnnotationLesson.class.getDeclaredMethod("sampleLesson", String.class);
        Topic topic = method.getAnnotation(Topic.class);
        check("反射读取注解的显式值和默认值",
                topic != null && topic.value().equals("Java 语法") && topic.order() == 1, topic);

        // 上一步只读了元数据。invoke 才会执行方法体，静态方法的接收者可以传 null。
        Object greeting = method.invoke(null, "Ada");
        check("反射调用带 String 参数的静态方法", "你好，Ada".equals(greeting), greeting);
        try {
            method.invoke(null, "");
            throw new IllegalStateException("空白姓名应该被拒绝");
        } catch (InvocationTargetException expected) {
            // 反射把目标方法抛出的异常包装起来。从 getCause 读取业务异常。
            Throwable cause = expected.getCause();
            check("反射调用保留原始异常", cause instanceof IllegalArgumentException, cause);
        }
    }
}
