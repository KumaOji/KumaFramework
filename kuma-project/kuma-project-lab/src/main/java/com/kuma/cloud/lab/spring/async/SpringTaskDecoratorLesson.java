package com.kuma.cloud.lab.spring.async;

import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;

/** 对照提交时捕获 ThreadLocal、工作线程恢复原值以及异常任务的清理。 */
public final class SpringTaskDecoratorLesson {
    private static final ThreadLocal<String> CONTEXT = new ThreadLocal<>();
    private static final String WORKER_BASELINE = "worker-baseline";

    private SpringTaskDecoratorLesson() {}

    public static void main(String[] args) throws Exception {
        List<String> beforeTasks = new CopyOnWriteArrayList<>();
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(1);
        executor.setMaxPoolSize(1);
        executor.setQueueCapacity(4);
        // 固定工作线程的原上下文，方便验证装饰器在任务退出后确实恢复了原值。
        executor.setThreadFactory(worker -> new Thread(() -> {
            CONTEXT.set(WORKER_BASELINE);
            try {
                worker.run();
            } finally {
                CONTEXT.remove();
            }
        }, "lesson-decorator"));
        executor.setTaskDecorator(task -> {
            // 装饰回调在提交时捕获调用方数据。真正运行时，再读取工作线程先前的值。
            String captured = CONTEXT.get();
            return () -> {
                String previous = CONTEXT.get();
                beforeTasks.add(previous);
                replaceContext(captured);
                try {
                    task.run();
                } finally {
                    // 线程会复用，即使任务异常，也要恢复工作线程原来的数据。
                    replaceContext(previous);
                }
            };
        });
        executor.initialize();

        try {
            CONTEXT.set("request-A");
            var first = executor.submit(CONTEXT::get);
            CONTEXT.set("request-B");
            var failing = executor.submit(() -> {
                throw new IllegalStateException(CONTEXT.get());
            });
            CONTEXT.remove();
            var unset = executor.submit(CONTEXT::get);

            String firstRequest = get(first);
            check("任务读取提交时捕获的 request-A", "request-A".equals(firstRequest), firstRequest);
            try {
                get(failing);
                throw new AssertionError("任务应抛出带 request-B 的异常");
            } catch (ExecutionException expected) {
                check("异常任务在 request-B 上下文内执行", "request-B".equals(expected.getCause().getMessage()), expected.getCause());
            }
            check("下一个无上下文任务不会看到前一请求，工作线程原值三次都得到恢复",
                    get(unset) == null && beforeTasks.equals(List.of(WORKER_BASELINE, WORKER_BASELINE, WORKER_BASELINE)),
                    beforeTasks);
        } finally {
            CONTEXT.remove();
            executor.shutdown();
        }
    }

    private static void replaceContext(String value) {
        if (value == null) {
            CONTEXT.remove();
        } else {
            CONTEXT.set(value);
        }
    }
}
