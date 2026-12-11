package com.kuma.cloud.lab.spring.async;

import org.springframework.aop.interceptor.AsyncUncaughtExceptionHandler;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.AsyncConfigurer;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ThreadPoolExecutor;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;

/** 对照 @Async 的代理调用、自调用、工作线程异常和饱和时的执行策略。 */
public final class SpringAsyncLesson {
    private static final String EXECUTOR = "lessonExecutor";

    private SpringAsyncLesson() {}

    record AsyncFailure(Throwable error, Method method, List<Object> arguments, Thread thread) {}

    @EnableAsync
    static class LessonBeans implements AsyncConfigurer {
        private final CompletableFuture<AsyncFailure> uncaught = new CompletableFuture<>();

        @Override
        public AsyncUncaughtExceptionHandler getAsyncUncaughtExceptionHandler() {
            return (error, method, args) -> uncaught.complete(new AsyncFailure(
                    error, method, Arrays.asList(args.clone()), Thread.currentThread()));
        }

        @Bean
        ThreadPoolTaskExecutor lessonExecutor() {
            var executor = new ThreadPoolTaskExecutor();
            executor.setCorePoolSize(1);
            executor.setMaxPoolSize(1);
            executor.setQueueCapacity(2);
            executor.setThreadNamePrefix("lesson-async-");
            return executor;
        }

        @Bean
        AsyncReader asyncReader() {
            return new AsyncReader();
        }
    }

    public static class AsyncReader {
        @Async(EXECUTOR)
        public CompletableFuture<Thread> read(CountDownLatch started, CountDownLatch allowCompletion) throws InterruptedException {
            started.countDown();
            await(allowCompletion);
            // Spring 已将这个方法放到执行器线程上，返回已完成 Future 交回方法的结果。
            return CompletableFuture.completedFuture(Thread.currentThread());
        }

        public CompletableFuture<Thread> readInternally() throws InterruptedException {
            // this 调用不会经过代理。使用已打开的门闩，使这个反例直接返回调用方线程。
            return this.read(new CountDownLatch(0), new CountDownLatch(0));
        }

        @Async(EXECUTOR)
        public CompletableFuture<String> fail() {
            throw new IllegalArgumentException("缺少书目编号");
        }

        @Async(EXECUTOR)
        public void failWithoutFuture(String title) {
            throw new IllegalStateException("无法更新：" + title);
        }
    }

    public static void main(String[] args) throws Exception {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            var reader = context.getBean(AsyncReader.class);
            var uncaught = context.getBean(LessonBeans.class).uncaught;
            Thread caller = Thread.currentThread();
            var started = new CountDownLatch(1);
            var allowCompletion = new CountDownLatch(1);
            var result = reader.read(started, allowCompletion);
            try {
                // 不依赖 sleep 猜测任务进度。确认任务已经开始，同时用另一个门闩阻止它完成。
                await(started);
                check("工作线程已开始，调用者拿到的 Future 尚未完成", !result.isDone(), result.isDone());
            } finally {
                allowCompletion.countDown();
            }
            Thread worker = get(result);
            check("代理调用使用指定的执行器线程",
                    worker != caller && worker.getName().startsWith("lesson-async-"), worker.getName());

            Thread internal = get(reader.readInternally());
            check("同对象自调用仍在调用者线程执行", internal == caller, internal.getName());

            // 调用处先得到 Future。工作线程的异常由 get 报告，用 getCause 保留原始失败原因。
            var failure = reader.fail();
            try {
                get(failure);
                throw new IllegalStateException("异步任务应该失败");
            } catch (ExecutionException expected) {
                check("读取 Future 时取得原始业务异常",
                        !uncaught.isDone() && expected.getCause() instanceof IllegalArgumentException
                                && "缺少书目编号".equals(expected.getCause().getMessage()), expected.getCause());
            }

            reader.failWithoutFuture("Java");
            AsyncFailure reported = get(uncaught);
            check("void 异步方法的异常交给处理器，保留原方法和实参",
                    reported.error() instanceof IllegalStateException
                            && "无法更新：Java".equals(reported.error().getMessage())
                            && reported.method().getName().equals("failWithoutFuture")
                            && reported.arguments().equals(List.of("Java")) && reported.thread() == worker,
                    reported);

            checkRejection(reader, context.getBean(ThreadPoolTaskExecutor.class), worker);
        }
    }

    private static void checkRejection(AsyncReader reader, ThreadPoolTaskExecutor executor, Thread worker) throws Exception {
        var started = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var rejectedStarted = new CountDownLatch(1);
        var running = reader.read(started, release);
        CompletableFuture<Thread> firstQueued;
        CompletableFuture<Thread> secondQueued;
        try {
            await(started);
            firstQueued = reader.read(new CountDownLatch(0), release);
            secondQueued = reader.read(new CountDownLatch(0), release);
            boolean rejected = false;
            try {
                reader.read(rejectedStarted, release);
            } catch (TaskRejectedException expected) {
                rejected = true;
            }
            check("一个任务正在执行且两个排队位置已满时，调用处立即收到任务拒绝异常",
                    rejected && !running.isDone() && executor.getQueueSize() == 2, executor.getQueueSize());

            // 让同一个已饱和执行器改用 CallerRunsPolicy，保持工作线程和队列状态一致。
            executor.getThreadPoolExecutor().setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
            Thread caller = Thread.currentThread();
            var inline = reader.read(new CountDownLatch(0), new CountDownLatch(0));
            check("CallerRunsPolicy 让饱和时的 @Async 任务在提交线程执行，返回时 Future 已完成",
                    inline.isDone() && get(inline) == caller && !running.isDone() && executor.getQueueSize() == 2,
                    caller.getName());
        } finally {
            release.countDown();
        }
        check("放行后已接受的任务完成，遭拒任务没有执行",
                get(running) == worker && get(firstQueued) == worker && get(secondQueued) == worker
                        && rejectedStarted.getCount() == 1, rejectedStarted.getCount());
        check("队列有空位后，新的异步调用又可被接受",
                get(reader.read(new CountDownLatch(0), release)) == worker, worker.getName());
    }
}
