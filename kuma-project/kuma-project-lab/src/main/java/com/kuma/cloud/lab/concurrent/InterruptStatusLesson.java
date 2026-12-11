package com.kuma.cloud.lab.concurrent;

import java.util.List;
import java.util.concurrent.CountDownLatch;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照读取、清除和恢复线程的中断标志。 */
public final class InterruptStatusLesson {
    private InterruptStatusLesson() {}

    public static void main(String[] args) throws Exception {
        workers(1, pool -> get(pool.submit(() -> {
            Thread worker = Thread.currentThread();
            try {
                worker.interrupt();
                boolean observed = worker.isInterrupted();
                boolean stillSet = worker.isInterrupted();
                boolean consumed = Thread.interrupted();
                boolean afterRead = worker.isInterrupted();
                check("isInterrupted 保留标志，Thread.interrupted 读取后清除",
                        observed && stillSet && consumed && !afterRead,
                        List.of(observed, stillSet, consumed, afterRead));

                // 先设置标志再进入可中断的等待，让异常路径可重复观察。
                worker.interrupt();
                try {
                    await(new CountDownLatch(1));
                    throw new IllegalStateException("带着中断标志进入等待应该抛异常");
                } catch (InterruptedException expected) {
                    boolean cleared = !worker.isInterrupted();
                    // 这一层处理了异常，恢复标志让上一层仍能看到中断请求。
                    worker.interrupt();
                    boolean restored = worker.isInterrupted();
                    check("await 抛出异常时标志已清除，重新中断可以恢复",
                            cleared && restored, List.of(cleared, restored));
                }
            } finally {
                // 这个实验拥有工作线程，结束前清理刻意设置的标志。
                Thread.interrupted();
            }
            return null;
        })));
    }
}
