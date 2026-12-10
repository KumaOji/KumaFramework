package com.kuma.cloud.lab.javacore.basics;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习 try-with-resources 的自动关闭、逆序关闭和受抑制异常。 */
public final class ResourceLesson {
    private ResourceLesson() {}

    public static void main(String[] args) throws IOException {
        run();
    }

    static void run() throws IOException {
        System.out.println("--- 资源处理：try-with-resources 和 AutoCloseable ---");
        StringReader reader = new StringReader("Java");
        // reader 在进入 try 前就已创建，变量保持不再赋值，可以直接写进资源列表。
        try (reader) {
            int first = reader.read();
            check("作用域内可以读取资源", first == 'J', (char) first);
        }

        try {
            reader.read();
            throw new IllegalStateException("预期读取已关闭的 reader 时失败");
        } catch (IOException expected) {
            check("离开 try 后自动关闭 reader", true, expected.getClass().getSimpleName());
        }
        checkSuppressedExceptions();
    }

    static void checkSuppressedExceptions() {
        List<String> events = new ArrayList<>();
        // 多个资源按声明的逆序关闭，close 抛出的异常附在代码块抛出的主异常上。
        try (Resource first = new Resource("first", events); Resource second = new Resource("second", events)) {
            throw new IllegalArgumentException("body");
        } catch (IllegalArgumentException expected) {
            Throwable[] suppressed = expected.getSuppressed();
            check("try-with-resources 逆序关闭与 suppressed", events.equals(List.of("second", "first"))
                    && suppressed.length == 2
                    && suppressed[0].getMessage().equals("second")
                    && suppressed[1].getMessage().equals("first"), events);
        }
    }

    private record Resource(String name, List<String> events) implements AutoCloseable {
        @Override
        public void close() {
            // 先记录关闭顺序，再故意抛异常，便于观察主异常上的 suppressed 数组。
            events.add(name);
            throw new IllegalStateException(name);
        }
    }
}
