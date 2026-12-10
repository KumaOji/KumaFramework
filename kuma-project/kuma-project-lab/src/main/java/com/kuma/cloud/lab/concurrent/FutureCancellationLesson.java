package com.kuma.cloud.lab.concurrent;

import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照任务启动前取消和任务运行中不请求中断的取消。 */
public final class FutureCancellationLesson {
    private FutureCancellationLesson() {}

    public static void main(String[] args) throws Exception {
        var executed = new AtomicBoolean();
        var waiting = new FutureTask<>(() -> executed.set(true), "完成");
        boolean accepted = waiting.cancel(false);
        waiting.run();
        check("开始前取消成功，随后调用 run 也不会执行任务体",
                accepted && waiting.isCancelled() && !executed.get(), waiting.state());

        workers(1, executor -> {
            var started = new CountDownLatch(1);
            var canFinish = new CountDownLatch(1);
            var finished = new CountDownLatch(1);
            var interrupted = new AtomicBoolean();
            var completedBody = new AtomicBoolean();
            var running = new FutureTask<>(() -> {
                started.countDown();
                try {
                    await(canFinish);
                    completedBody.set(true);
                    return "任务体已经返回";
                } catch (InterruptedException failure) {
                    interrupted.set(true);
                    throw failure;
                } finally {
                    finished.countDown();
                }
            });
            executor.execute(running);
            try {
                await(started);
                // 对这个正在运行的 FutureTask，cancel(false) 改变结果状态，不会向工作线程发中断。
                check("Future 已取消，但任务体仍在等待放行",
                        running.cancel(false) && running.isCancelled() && finished.getCount() == 1,
                        running.state());
            } finally {
                canFinish.countDown();
            }
            await(finished);
            try {
                get(running);
                throw new IllegalStateException("已取消的 Future 不应提供任务值");
            } catch (CancellationException expected) {
                check("任务体正常退出后，Future 仍保持取消状态",
                        completedBody.get() && !interrupted.get() && running.isCancelled(), expected.getClass().getSimpleName());
            }
        });
    }
}
