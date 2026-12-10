package com.kuma.cloud.lab.javacore.basics;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用同一个对象练习实现多个接口、调用默认方法和接口静态方法。 */
public final class InterfaceLesson {
    private InterfaceLesson() {}

    private interface Printable {
        String body();

        // default 方法提供可继承的实现，它可以调用由实现类提供的 body()。
        default String printLine() {
            return "[" + body() + "]";
        }

        static String heading() {
            return "学习笔记";
        }
    }

    private interface Identifiable {
        int id();
    }

    private static final class Note implements Printable, Identifiable {
        private final int id;
        private final String text;

        Note(int id, String text) {
            this.id = id;
            this.text = text;
        }

        // 接口的抽象方法具有 public 访问权限，实现时保持该访问权限。
        @Override
        public String body() {
            return text;
        }

        @Override
        public int id() {
            return id;
        }
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 接口：implements、默认方法和静态方法 ---");
        Note note = new Note(7, "Java 接口");
        // 两个接口引用指向同一个对象。声明类型决定当前引用可以调用哪些方法。
        Printable printable = note;
        Identifiable identifiable = note;
        check("通过两个接口使用同一个对象",
                printable.printLine().equals("[Java 接口]") && identifiable.id() == 7, printable.printLine());

        // 接口静态方法通过接口名调用。
        // printable.heading() 无法编译。heading 属于 Printable 接口自身。
        check("通过接口名调用静态方法", Printable.heading().equals("学习笔记"), Printable.heading());
    }
}
