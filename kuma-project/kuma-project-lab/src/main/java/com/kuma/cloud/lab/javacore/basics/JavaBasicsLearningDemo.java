package com.kuma.cloud.lab.javacore.basics;

import com.kuma.cloud.lab.concurrent.ThreadBasicsLesson;
import com.kuma.cloud.lab.concurrent.VolatileLesson;
import com.kuma.cloud.lab.javacore.jvm.ClassLoadingLesson;
import com.kuma.cloud.lab.javacore.jvm.MarkWordLesson;

/**
 * Java 基础实验入口。把课程名作为第一个命令行参数，就能在独立的 JVM 中运行该课程。
 * 检查失败会直接抛异常，默认的 JVM 启动参数也会执行这些检查。
 */
public final class JavaBasicsLearningDemo {
    private JavaBasicsLearningDemo() {}

    public static void main(String[] args) throws Exception {
        // 无参数时按顺序运行全部实验。单独复习时传入一个下面列出的课程名。
        String lesson = args.length == 0 ? "all" : args[0];
        switch (lesson) {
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
            case "all" -> {
                // 类初始化和对象初始化都依赖第一次主动使用，重新验证时用新的 JVM。
                SyntaxLesson.run();
                ThreadBasicsLesson.threads();
                ThreadBasicsLesson.threadPool();
                ThreadBasicsLesson.futures();
                VolatileLesson.run();
                ObjectLesson.run();
                MarkWordLesson.run();
                ClassLoadingLesson.run();
                ObjectSemanticsLessons.inheritance();
                ObjectSemanticsLessons.abstraction();
                ObjectSemanticsLessons.initialization();
                ObjectSemanticsLessons.passing();
            }
            default -> throw new IllegalArgumentException("Choose all|syntax|threads|threadpool|future|volatile|objects|markword"
                    + "|classloading|inheritance|abstract|initialization|passing");
        }
        System.out.println("Java basics: " + lesson + " passed");
    }

}
