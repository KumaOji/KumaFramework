package com.kuma.cloud.lab.concurrent;

import java.util.List;
import java.util.concurrent.StructuredTaskScope;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照结构化子任务和普通线程池任务中的 ScopedValue。 */
@SuppressWarnings("preview")
public final class ScopedValuePropagationLesson {
    private static final ScopedValue<String> REQUEST = ScopedValue.newInstance();

    private ScopedValuePropagationLesson() {}

    public static void main(String[] args) throws Exception {
        workers(1, pool -> {
            ScopedValue.where(REQUEST, "request-42").call(() -> {
                // 在绑定内部打开任务作用域，使 fork 的子任务继承同一绑定。
                try (var scope = StructuredTaskScope.<String>open()) {
                    var inherited = scope.fork(REQUEST::get);
                    var rebound = scope.fork(() -> ScopedValue.where(REQUEST, "child").call(REQUEST::get));
                    scope.join();
                    String parent = REQUEST.get();
                    check("结构化子任务继承绑定，子任务重绑只影响自己的调用范围",
                            inherited.get().equals("request-42") && rebound.get().equals("child")
                                    && parent.equals("request-42"), List.of(inherited.get(), rebound.get(), parent));
                }

                boolean workerBound = get(pool.submit(REQUEST::isBound));
                check("向普通线程池提交任务时，调用方的绑定没有传播", !workerBound, workerBound);

                String request = REQUEST.get();
                var workerValue = get(pool.submit(() -> ScopedValue.where(REQUEST, request).call(REQUEST::get)));
                boolean afterTask = get(pool.submit(REQUEST::isBound));
                check("显式传值并在任务入口重新绑定，线程复用时不会残留",
                        workerValue.equals(request) && !afterTask, List.of(workerValue, afterTask));
                return null;
            });
            check("父调用退出后也恢复为未绑定", !REQUEST.isBound(), REQUEST.isBound());
        });
    }
}
