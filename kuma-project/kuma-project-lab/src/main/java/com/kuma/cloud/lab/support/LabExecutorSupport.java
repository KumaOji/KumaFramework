package com.kuma.cloud.lab.support;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

public final class LabExecutorSupport {
    private LabExecutorSupport() {}

    public static void stop(ExecutorService pool) throws InterruptedException {
        pool.shutdownNow();
        if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("实验线程未退出");
        }
    }
}
