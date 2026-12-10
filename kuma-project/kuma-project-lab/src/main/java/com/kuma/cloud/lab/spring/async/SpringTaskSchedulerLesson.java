package com.kuma.cloud.lab.spring.async;

import org.springframework.scheduling.concurrent.ThreadPoolTaskScheduler;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;

/** 运行一次性任务，观察其执行线程和另一个未来任务的取消。 */
public final class SpringTaskSchedulerLesson {
    private SpringTaskSchedulerLesson() {}

    public static void main(String[] args) throws Exception {
        var scheduler = new ThreadPoolTaskScheduler();
        scheduler.setPoolSize(1);
        scheduler.setThreadNamePrefix("lesson-schedule-");
        scheduler.setRemoveOnCancelPolicy(true);
        scheduler.initialize();

        try {
            var worker = new AtomicReference<Thread>();
            var now = scheduler.schedule(() -> worker.set(Thread.currentThread()), Instant.now());
            get(now);
            check("到期任务在调度线程上执行",
                    worker.get() != null && worker.get() != Thread.currentThread()
                            && worker.get().getName().startsWith("lesson-schedule-"), worker.get());

            // 选一个足够远的开始时间，可立即观察取消而无需等待任务到期。
            var ran = new AtomicBoolean();
            var future = scheduler.schedule(() -> ran.set(true), Instant.now().plus(Duration.ofDays(1)));
            boolean removed = future.cancel(false);
            check("入队任务取消后尚未执行，并立即移出调度队列",
                    removed && future.isCancelled() && !ran.get() && scheduler.getScheduledThreadPoolExecutor().getQueue().isEmpty(),
                    future.isCancelled());
            try {
                get(future);
                throw new IllegalStateException("已取消任务不应返回成功结果");
            } catch (CancellationException expected) {
                // 取消是独立的完成状态，不能把已结束的 ScheduledFuture 一律当成执行成功。
                check("等待已取消的任务得到 CancellationException", future.isDone(), expected.getClass().getSimpleName());
            }
        } finally {
            scheduler.shutdown();
        }
    }
}
