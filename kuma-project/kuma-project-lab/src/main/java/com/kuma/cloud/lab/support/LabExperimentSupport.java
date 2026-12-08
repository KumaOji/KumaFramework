package com.kuma.cloud.lab.support;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

/** Shared checks and bounded waits for the standalone lab experiments. */
public final class LabExperimentSupport {
    private LabExperimentSupport() {}

    public static void check(String label, boolean condition, Object evidence) {
        System.out.println(label + " = " + evidence + "; check=" + condition);
        if (!condition) {
            throw new IllegalStateException(label + ": " + evidence);
        }
    }

    public static void await(CountDownLatch latch) throws InterruptedException {
        if (!latch.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Latch timed out");
        }
    }

    public static <T> T get(Future<T> future) throws Exception {
        return future.get(10, TimeUnit.SECONDS);
    }

    public static <T> Future<T> submit(ExecutorService pool, Callable<T> task) {
        return pool.submit(task);
    }

    public static void until(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (!condition.getAsBoolean()) {
            if (Thread.interrupted()) {
                throw new InterruptedException();
            }
            if (System.nanoTime() >= deadline) {
                throw new IllegalStateException("Observation timed out");
            }
            TimeUnit.MILLISECONDS.sleep(1);
        }
    }

    @FunctionalInterface
    public interface Work {
        void run(ExecutorService pool) throws Exception;
    }

    public static void workers(int size, Work work) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(size);
        try {
            work.run(pool);
        } finally {
            stop(pool);
        }
    }

    public static void stop(ExecutorService pool) throws InterruptedException {
        pool.shutdownNow();
        if (!pool.awaitTermination(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Workers did not terminate");
        }
    }
}
