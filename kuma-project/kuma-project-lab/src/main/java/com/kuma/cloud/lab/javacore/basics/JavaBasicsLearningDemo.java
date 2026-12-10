package com.kuma.cloud.lab.javacore.basics;

import com.kuma.cloud.lab.concurrent.ThreadBasicsLesson;
import com.kuma.cloud.lab.concurrent.VolatileLesson;
import com.kuma.cloud.lab.javacore.jvm.ClassLoadingLesson;
import com.kuma.cloud.lab.javacore.jvm.MarkWordLesson;

import java.util.List;

/**
 * Java 基础实验入口。把课程名作为第一个命令行参数，就能在独立的 JVM 中运行该课程。
 * 检查失败会直接抛异常，默认的 JVM 启动参数也会执行这些检查。
 */
public final class JavaBasicsLearningDemo {
    private static final List<String> FOUNDATIONS = List.of(
            "hello", "source", "variables", "operators", "control-flow", "methods", "passing", "input",
            "arrays", "strings", "conversions", "wrappers",
            "classes", "inheritance", "interfaces", "enums", "record",
            "exceptions", "resources", "generics", "collections",
            "lambdas", "streams", "optional");
    private static final List<String> FOLLOW_UP = List.of(
            "objects", "abstract", "initialization", "modifiers", "nested-types", "annotations", "syntax",
            "threads", "threadpool", "future", "volatile", "markword", "classloading");

    private JavaBasicsLearningDemo() {}

    public static void main(String[] args) throws Exception {
        // 无参数时按顺序运行全部实验。单独复习时传入一个下面列出的课程名。
        String lesson = args.length == 0 ? "all" : args[0];
        if (lesson.equals("all") || lesson.equals("syntax-zero")) {
            for (String foundation : FOUNDATIONS) {
                runLesson(foundation);
            }
            if (lesson.equals("all")) {
                for (String followUp : FOLLOW_UP) {
                    runLesson(followUp);
                }
            }
        } else {
            runLesson(lesson);
        }
        System.out.println("Java basics: " + lesson + " passed");
    }

    private static void runLesson(String lesson) throws Exception {
        switch (lesson) {
            case "hello" -> HelloJavaLesson.main(new String[0]);
            case "source" -> SourceSyntaxLesson.run();
            case "variables" -> JavaSyntaxBasicsLessons.variables();
            case "operators" -> JavaSyntaxBasicsLessons.operators();
            case "control-flow" -> JavaSyntaxBasicsLessons.controlFlow();
            case "strings" -> JavaSyntaxBasicsLessons.strings();
            case "arrays" -> JavaSyntaxBasicsLessons.arrays();
            case "methods" -> JavaSyntaxBasicsLessons.methods();
            case "input" -> ConsoleInputLesson.run();
            case "conversions" -> TypeConversionLesson.run();
            case "wrappers" -> WrapperLesson.run();
            case "collections" -> CollectionLesson.run();
            case "streams" -> StreamLesson.run();
            case "optional" -> OptionalLesson.run();
            case "classes" -> ClassLesson.run();
            case "interfaces" -> InterfaceLesson.run();
            case "record" -> RecordLesson.run();
            case "generics" -> GenericsLesson.run();
            case "lambdas" -> LambdaLesson.run();
            case "exceptions" -> ExceptionLesson.run();
            case "resources" -> ResourceLesson.run();
            case "enums" -> EnumLesson.run();
            case "annotations" -> AnnotationLesson.run();
            case "modifiers" -> MemberModifiersLesson.run();
            case "nested-types" -> NestedTypesLesson.run();
            case "syntax" -> SyntaxLesson.run();
            case "threads" -> ThreadBasicsLesson.threads();
            case "threadpool" -> ThreadBasicsLesson.threadPool();
            case "future" -> ThreadBasicsLesson.futures();
            case "volatile" -> VolatileLesson.run();
            case "objects" -> ObjectLesson.run();
            case "markword" -> MarkWordLesson.run();
            case "classloading" -> ClassLoadingLesson.run();
            case "inheritance" -> ObjectSemanticsLessons.inheritance();
            case "abstract" -> ObjectSemanticsLessons.abstraction();
            case "initialization" -> ObjectSemanticsLessons.initialization();
            case "passing" -> ObjectSemanticsLessons.passing();
            default -> throw new IllegalArgumentException("未知课名 " + lesson + "。可选 all、syntax-zero 或 "
                    + FOUNDATIONS + "、" + FOLLOW_UP);
        }
    }
}
