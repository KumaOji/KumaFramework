package com.kuma.cloud.lab.concurrent;

import java.time.Duration;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 运行 JDK 25 预览功能 StructuredTaskScope，观察子任务的完成与取消。 */
@SuppressWarnings("preview")
public final class StructuredConcurrencyLesson {
    private StructuredConcurrencyLesson() {}

    public static void main(String[] args) throws InterruptedException {
        // scope 管理一组子任务的生命周期。先 fork，再由打开作用域的线程统一 join。
        try (var scope = StructuredTaskScope.<Integer>open()) {
            var javaPages = scope.fork(() -> 20);
            var springPages = scope.fork(() -> 22);
            scope.join();
            int total = javaPages.get() + springPages.get();
            check("两个子任务均成功后才能合并结果", total == 42, total);
        }

        var siblingStarted = new CountDownLatch(1);
        var allowFinish = new CountDownLatch(1);
        var siblingInterrupted = new AtomicBoolean();
        // 一个子任务失败时，本策略会取消其他子任务；本例被取消的任务会配合响应中断。
        try (var scope = StructuredTaskScope.open(StructuredTaskScope.Joiner.<String>awaitAllSuccessfulOrThrow(),
                config -> config.withTimeout(Duration.ofSeconds(10)))) {
            scope.fork(() -> {
                siblingStarted.countDown();
                try {
                    await(allowFinish);
                    return "完成";
                } catch (InterruptedException interrupted) {
                    siblingInterrupted.set(true);
                    throw interrupted;
                }
            });
            scope.fork(() -> {
                // 先确认另一个任务已启动，避免失败恰好发生在它启动前。
                await(siblingStarted);
                throw new IllegalArgumentException("课程读取失败");
            });
            try {
                scope.join();
                throw new IllegalStateException("有子任务失败时 join 应该抛异常");
            } catch (StructuredTaskScope.FailedException expected) {
                check("join 报告子任务失败并启动取消", scope.isCancelled()
                        && expected.getCause() instanceof IllegalArgumentException
                        && "课程读取失败".equals(expected.getCause().getMessage()), expected.getCause());
            } finally {
                // 若实验断言失败，也允许其他任务离开门闩，避免阻塞资源释放。
                if (!scope.isCancelled()) {
                    allowFinish.countDown();
                }
            }
        }
        // close 会等作用域内的线程退出。这里检查已发生的中断，无需使用 sleep 推测。
        check("关闭作用域后可以确认兄弟任务收到了中断", siblingInterrupted.get(), siblingInterrupted.get());
    }
}
