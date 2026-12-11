package com.kuma.cloud.lab.spring.async;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Future;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;

/** 对照 Spring 异步代理返回的两类 Future 如何处理取消。 */
public final class SpringAsyncCancellationLesson {
    private static final String EXECUTOR = "lessonExecutor";

    private SpringAsyncCancellationLesson() {}

    @EnableAsync
    static class LessonBeans {
        @Bean(EXECUTOR)
        ThreadPoolTaskExecutor executor() {
            var executor = new ThreadPoolTaskExecutor();
            executor.setCorePoolSize(1);
            executor.setMaxPoolSize(1);
            return executor;
        }

        @Bean
        AsyncWork asyncWork() {
            return new AsyncWork();
        }
    }

    record WorkGate(CountDownLatch started, CountDownLatch release, CompletableFuture<Boolean> interrupted) {
        WorkGate() {
            this(new CountDownLatch(1), new CountDownLatch(1), new CompletableFuture<>());
        }

        String run() throws InterruptedException {
            started.countDown();
            try {
                await(release);
                interrupted.complete(Thread.currentThread().isInterrupted());
                return "完成";
            } catch (InterruptedException failure) {
                interrupted.complete(true);
                throw failure;
            }
        }
    }

    public static class AsyncWork {
        @Async(EXECUTOR)
        public Future<String> submitFuture(WorkGate gate) throws InterruptedException {
            return CompletableFuture.completedFuture(gate.run());
        }

        @Async(EXECUTOR)
        public CompletableFuture<String> submitCompletable(WorkGate gate) throws InterruptedException {
            return CompletableFuture.completedFuture(gate.run());
        }
    }

    public static void main(String[] args) throws Exception {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            AsyncWork work = context.getBean(AsyncWork.class);

            var futureGate = new WorkGate();
            Future<String> future = work.submitFuture(futureGate);
            try {
                await(futureGate.started());
                boolean accepted = future.cancel(true);
                boolean interrupted = get(futureGate.interrupted());
                check("取消 Future 后，等待中的工作线程收到中断",
                        accepted && future.isCancelled() && interrupted, List.of(future.state(), interrupted));
            } finally {
                futureGate.release().countDown();
            }

            var completableGate = new WorkGate();
            CompletableFuture<String> completable = work.submitCompletable(completableGate);
            try {
                await(completableGate.started());
                check("取消 CompletableFuture 后，任务体仍在等待放行",
                        completable.cancel(true) && completable.isCancelled() && !completableGate.interrupted().isDone(),
                        completable.state());
            } finally {
                completableGate.release().countDown();
            }
            boolean interrupted = get(completableGate.interrupted());
            // 单线程执行器要等当前任务真正退出，才能执行这条探测任务。
            get(context.getBean(ThreadPoolTaskExecutor.class).submit(() -> null));
            check("任务体正常退出后，调用方的 CompletableFuture 仍处于取消状态",
                    !interrupted && completable.isCancelled(), List.of(completable.state(), interrupted));
        }
    }
}
