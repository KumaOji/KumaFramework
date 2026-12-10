package com.kuma.cloud.lab.concurrent;

import java.util.Objects;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorCompletionService;
import java.util.concurrent.TimeUnit;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照任务提交顺序、完成顺序和异常任务的出队行为。 */
public final class CompletionServiceLesson {
    private CompletionServiceLesson() {}

    public static void main(String[] args) throws Exception {
        workers(2, executor -> {
            var completions = new ExecutorCompletionService<String>(executor);
            var slowStarted = new CountDownLatch(1);
            var allowSlow = new CountDownLatch(1);
            var slow = completions.submit(() -> {
                slowStarted.countDown();
                await(allowSlow);
                return "慢任务";
            });
            try {
                // 固定第一个任务等候，再提交可以立即完成的工作。先提交顺序与先完成顺序因此不同。
                await(slowStarted);
                var fast = completions.submit(() -> "快任务");
                var first = Objects.requireNonNull(completions.poll(5, TimeUnit.SECONDS), "没有收到已完成任务");
                String firstResult = get(first);
                check("完成队列先返回后提交的快任务",
                        first == fast && firstResult.equals("快任务") && !slow.isDone(), firstResult);
            } finally {
                allowSlow.countDown();
            }
            var second = Objects.requireNonNull(completions.poll(5, TimeUnit.SECONDS), "没有收到慢任务");
            String secondResult = get(second);
            check("放行慢任务后，它也进入完成队列", second == slow && secondResult.equals("慢任务"), secondResult);

            completions.submit(() -> {
                throw new IllegalArgumentException("无法读取课程");
            });
            var failed = Objects.requireNonNull(completions.poll(5, TimeUnit.SECONDS), "没有收到失败任务");
            // 完成队列同时包含成功和失败。取出 Future 还需要检查它的结果。
            try {
                get(failed);
                throw new IllegalStateException("读取失败任务时应该抛异常");
            } catch (ExecutionException expected) {
                check("异常任务也已出队，并保留原始失败原因",
                        expected.getCause() instanceof IllegalArgumentException
                                && "无法读取课程".equals(expected.getCause().getMessage()),
                        expected.getCause());
            }
        });
    }
}
