package com.kuma.cloud.lab.concurrent;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;

/** 对照一次等待超时、Future 自身超时及独立消费方的回退。 */
public final class FutureTimeoutLesson {
    private FutureTimeoutLesson() {}

    public static void main(String[] args) throws Exception {
        var waiting = new CompletableFuture<String>();
        boolean waitExpired = false;
        try {
            waiting.get(0, TimeUnit.MILLISECONDS);
        } catch (TimeoutException expected) {
            waitExpired = true;
        }
        boolean waitingPending = !waiting.isDone();
        boolean completed = waiting.complete("ready");
        String ready = get(waiting);
        check("get 的等待期限到期后，Future 仍可正常完成",
                waitExpired && waitingPending && completed && "ready".equals(ready), ready);

        var shared = new CompletableFuture<String>();
        var limited = shared.orTimeout(0, TimeUnit.MILLISECONDS);
        boolean futureExpired = false;
        try {
            get(limited);
        } catch (ExecutionException expected) {
            futureExpired = expected.getCause() instanceof TimeoutException;
        }
        boolean acceptedLate = shared.complete("late");
        check("orTimeout 返回同一个 Future，超时完成后会拒绝迟到的结果",
                limited == shared && futureExpired && shared.isCompletedExceptionally() && !acceptedLate,
                shared.state());

        var source = new CompletableFuture<String>();
        var consumer = source.copy().completeOnTimeout("cached", 0, TimeUnit.MILLISECONDS);
        String fallback = get(consumer);
        boolean sourcePending = !source.isDone();
        boolean accepted = source.complete("fresh");
        String fresh = get(source);
        check("在副本上回退只影响当前消费方，原阶段仍可提供新结果",
                "cached".equals(fallback) && sourcePending && accepted && "fresh".equals(fresh)
                        && fallback.equals(get(consumer)),
                List.of(fresh, fallback));
    }
}
