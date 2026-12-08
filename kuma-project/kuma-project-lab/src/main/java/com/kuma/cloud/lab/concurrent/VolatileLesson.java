package com.kuma.cloud.lab.concurrent;

import com.kuma.boot.common.model.Callable;

import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Future;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用一次跨线程发布和两种计数方式，分别观察可见性与原子性。 */
public final class VolatileLesson {
    // 调用 run() 的线程和线程池任务共享同一个 State 实例。
    private static final class State {
        // 普通字段，初始值为 0。读线程通过 ready 的发布顺序看到写入的值。
        int payload;
        // 初始值为 false。写线程准备好数据后，将它设为 true。
        volatile boolean ready;
        // 初始值为 0。单次读写有 volatile 语义，读、加一、写回仍可以交错。
        volatile int counter;
    }

    public static void run() throws Exception {
        System.out.println("--- volatile：可见性、发布、复合操作非原子 ---");
        State state = new State();
        // 两个工作线程可以同时运行后面的计数任务。退出 try 时自动关闭线程池。
        try (var pool = Executors.newFixedThreadPool(2)) {
            // submit 把读任务交给线程池，Future 保存任务完成后的读取结果。
            Future<Integer> reader = pool.submit(() -> {
                // 从读任务开始执行时计时，给自旋设置约 5 秒的等待上限。
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
                // 每轮重新读取 volatile 标记，读到 true 后退出循环。
                while (!state.ready) {
                    // 超时或收到中断时让任务失败，结束自旋。
                    if (Thread.currentThread().isInterrupted() || System.nanoTime() > deadline)
                        throw new IllegalStateException("volatile publication timed out");
                    // 提示 JVM 当前线程正在忙等。跨线程的可见性由 ready 的读写提供。
                    Thread.onSpinWait();
                }
                // 看到 true 后再读普通字段。ready 建立的 happens-before 关系传递到 payload。
                return state.payload;
            });
            // 调用 run() 的线程先写数据，再写 volatile 标记。顺序决定了哪些写入被发布。
            state.payload = 42;
            state.ready = true;
            // 从调用 get() 起最多等 6 秒，取得读任务返回的值并与 42 比较。
            check("先写 payload 再 volatile 发布", reader.get(6, TimeUnit.SECONDS) == 42, "payload=42");

            // 两个线程都完成本轮读取后才允许写入，保证它们读到同一个旧值。
            CyclicBarrier bothRead = new CyclicBarrier(2);
            // 两个线程都完成本轮更新后才进入下一轮，防止读写跨轮交错。
            CyclicBarrier bothWrote = new CyclicBarrier(2);
            // 对照组也从 0 开始，每次自增用一个原子操作完成。
            AtomicInteger atomic = new AtomicInteger();
            // 显式指定 Lambda 的目标类型 Callable<Void>。任务结束时返回 null。
            var task = (java.util.concurrent.Callable<Void>) () -> {
                for (int i = 0; i < 100; i++) {
                    // 展开 counter++。先读共享计数器，把旧值保存在各自的局部变量中。
                    int before = state.counter;
                    // 每轮在屏障处最多等 5 秒。两边都读完后，各自用之前的旧值计算。
                    bothRead.await(5, TimeUnit.SECONDS);
                    // 例如第一轮两边都读到 0，也都写回 1，所以只累计了一次。
                    state.counter = before + 1;
                    // 原子自增会保留两个线程各自的加一效果。这里不使用它返回的新值。
                    atomic.incrementAndGet();
                    // 两边都完成 counter 和 atomic 的更新后，屏障才放行下一轮。
                    bothWrote.await(5, TimeUnit.SECONDS);
                }
                return null;
            };
            // 同一个任务提交两次。两次执行各有自己的 i 和 before，共享计数器和屏障。
            Future<Void> first = pool.submit(task);
            Future<Void> second = pool.submit(task);
            // 两次 get() 各自最多等 15 秒。任务都完成后再读取最终结果。
            first.get(15, TimeUnit.SECONDS);
            second.get(15, TimeUnit.SECONDS);
            // 固定交错让 volatile 计数每轮增加 1，原子计数每轮增加 2。
            check("强制相同读取值：volatile 丢失更新", state.counter == 100, state.counter);
            check("AtomicInteger 对照", atomic.get() == 200, atomic.get());
        }
        System.out.println("屏障用于固定交错；此实验不统计自然 counter++ 的丢失频率。普通字段自旋也不保证复现不可见。");
    }
}
