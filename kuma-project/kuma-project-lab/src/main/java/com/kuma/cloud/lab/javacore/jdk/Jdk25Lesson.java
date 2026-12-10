package com.kuma.cloud.lab.javacore.jdk;

// module import 让 java.base 导出的类型可以用简单类名引用，例如 AtomicInteger 和 Executors。
import module java.base;

/** 演示模块导入、ScopedValue 和 JDK 25 的构造器前置语句。 */
final class Jdk25Lesson {
    private static final ScopedValue<String> REQUEST = ScopedValue.newInstance();
    private static final AtomicInteger BASE_CALLS = new AtomicInteger();
    private Jdk25Lesson() { }

    static void run() throws Exception {
        JdkVersionLearningDemo.check(!REQUEST.isBound(), "作用域初始应未绑定");
        // where 在 run 调用期间建立绑定，readRequest 在调用链下游读取当前值。
        ScopedValue.where(REQUEST, "outer").run(() -> {
            JdkVersionLearningDemo.check(readRequest().equals("outer"), "作用域读取错误");
            // 内层暂时绑定另一个值。执行结束后，调用链恢复到外层绑定。
            ScopedValue.where(REQUEST, "inner").run(() ->
                    JdkVersionLearningDemo.check(readRequest().equals("inner"), "嵌套重绑定错误"));
            JdkVersionLearningDemo.check(readRequest().equals("outer"), "嵌套退出后应恢复外层");
        });
        JdkVersionLearningDemo.check(!REQUEST.isBound(), "正常退出后绑定应释放");
        // 即使 run 抛异常，退出动态作用域时也会恢复绑定状态。
        JdkVersionLearningDemo.expect(IllegalArgumentException.class, () ->
                ScopedValue.where(REQUEST, "failing").run(() -> { throw new IllegalArgumentException("simulated"); }));
        JdkVersionLearningDemo.check(!REQUEST.isBound(), "异常退出后绑定应释放");
        JdkVersionLearningDemo.expect(NoSuchElementException.class, REQUEST::get);
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // 两个任务各自在自己的虚拟线程中建立绑定，call 把读取结果交给 Future。
            var a = executor.submit(() -> ScopedValue.where(REQUEST, "A").call(Jdk25Lesson::readRequest));
            var b = executor.submit(() -> ScopedValue.where(REQUEST, "B").call(Jdk25Lesson::readRequest));
            JdkVersionLearningDemo.check(a.get(5, TimeUnit.SECONDS).equals("A")
                    && b.get(5, TimeUnit.SECONDS).equals("B"), "线程绑定应隔离");
        }
        // 计数器记录父类构造器的调用次数，用来观察校验发生在何时。
        int before = BASE_CALLS.get();
        JdkVersionLearningDemo.expect(IllegalArgumentException.class, () -> new Person(" "));
        JdkVersionLearningDemo.check(BASE_CALLS.get() == before, "验证失败不应调用父构造器");
        Person person = new Person(" Kuma ");
        JdkVersionLearningDemo.check(person.name.equals("Kuma") && BASE_CALLS.get() == before + 1, "super 之前的处理错误");
        System.out.println("ScopedValue 嵌套/异常清理/线程隔离；module import；super 之前验证与转换通过。");
    }

    private static String readRequest() { return REQUEST.get(); }

    private static class Named {
        final String name;
        Named(String name) { this.name = name; BASE_CALLS.incrementAndGet(); }
    }

    private static final class Person extends Named {
        Person(String raw) {
            // 在调用 super 前处理参数。这里使用入参和局部变量。
            String normalized = Objects.requireNonNull(raw).strip();
            if (normalized.isEmpty()) throw new IllegalArgumentException("empty name");
            super(normalized); // 把通过校验的名称交给父类保存。
        }
    }
}
