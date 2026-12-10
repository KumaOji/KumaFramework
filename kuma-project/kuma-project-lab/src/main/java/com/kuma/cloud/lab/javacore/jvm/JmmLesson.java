package com.kuma.cloud.lab.javacore.jvm;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.Arrays;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * 两个线程分别先写自己的字段，再读对方的字段。普通字段允许两边都读到 0。
 * 两个字段都使用 volatile 时，双零结果会要求一个互相矛盾的读写顺序。
 * 屏障只协调每轮的开始和结束，轮内两个线程的操作可以交错。
 */
public final class JmmLesson {
    private static final int ITERATIONS = 10_000;
    private int x, y, r1, r2, payload;
    private volatile int vx, vy;
    private boolean ready;
    private static final VarHandle READY;
    static {
        try {
            // 查找 ready 字段的 VarHandle，同一个普通字段可用指定的访问模式读写。
            READY = MethodHandles.lookup().findVarHandle(JmmLesson.class, "ready", boolean.class);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }
    private JmmLesson() { }

    public static void run() throws Exception {
        new JmmLesson().storeBuffering(false);
        new JmmLesson().storeBuffering(true);
        new JmmLesson().releaseAcquire();
    }

    private void storeBuffering(boolean useVolatile) throws Exception {
        // 两个工作线程加上调用方共三个参与者，每轮复用同一屏障两次。
        CyclicBarrier phase = new CyclicBarrier(3);
        var pool = Executors.newFixedThreadPool(2);
        long[] outcomes = new long[4];
        try {
            var first = pool.submit(() -> actor(phase, useVolatile, true));
            var second = pool.submit(() -> actor(phase, useVolatile, false));
            for (int i = 0; i < ITERATIONS; i++) {
                // 先清零，再放行工作线程，等两边都完成后读取和统计结果。
                x = y = vx = vy = r1 = r2 = 0;
                phase.await(10, TimeUnit.SECONDS);
                phase.await(10, TimeUnit.SECONDS);
                MemoryLearningDemo.check((r1 == 0 || r1 == 1) && (r2 == 0 || r2 == 1), "非法读取结果");
                outcomes[r1 * 2 + r2]++; // 将两位二进制结果编码为数组下标 0 到 3。
            }
            first.get(10, TimeUnit.SECONDS);
            second.get(10, TimeUnit.SECONDS);
            if (useVolatile) MemoryLearningDemo.check(outcomes[0] == 0, "volatile 不允许 (0,0)");
            System.out.printf("Store buffering %s [(0,0),(0,1),(1,0),(1,1)]=%s%n",
                    useVolatile ? "volatile" : "plain", Arrays.toString(outcomes));
        } finally {
            pool.shutdownNow();
            MemoryLearningDemo.check(pool.awaitTermination(10, TimeUnit.SECONDS), "实验线程退出超时");
        }
    }

    private void actor(CyclicBarrier phase, boolean useVolatile, boolean first) {
        try {
            for (int i = 0; i < ITERATIONS; i++) {
                phase.await(10, TimeUnit.SECONDS);
                if (useVolatile) {
                    if (first) { vx = 1; r1 = vy; } else { vy = 1; r2 = vx; }
                } else {
                    if (first) { x = 1; r1 = y; } else { y = 1; r2 = x; }
                }
                phase.await(10, TimeUnit.SECONDS);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Store buffering actor failed", e);
        }
    }

    /** 读任务在自身线程里验证发布结果，调用方随后用 Future 等待两个任务结束。 */
    private void releaseAcquire() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        try {
            var reader = pool.submit(() -> {
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
                // 读到 release 写入的 true 后，acquire 使后面的 payload 读取看到发布前的写入。
                while (!(boolean) READY.getAcquire(this)) {
                    if (Thread.currentThread().isInterrupted() || System.nanoTime() - deadline >= 0)
                        throw new IllegalStateException("acquire 等待超时");
                    Thread.onSpinWait();
                }
                MemoryLearningDemo.check(payload == 42, "release/acquire 发布失败");
            });
            var writer = pool.submit(() -> {
                // 顺序很重要，先准备数据，再通过 ready 发布。
                payload = 42;
                READY.setRelease(this, true);
            });
            reader.get(15, TimeUnit.SECONDS);
            writer.get(15, TimeUnit.SECONDS);
            System.out.println("VarHandle release/acquire：普通字段 payload=42 发布通过。");
        } finally {
            pool.shutdownNow();
            MemoryLearningDemo.check(pool.awaitTermination(10, TimeUnit.SECONDS), "发布实验退出超时");
        }
    }
}
