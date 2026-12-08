package com.kuma.cloud.lab.concurrent;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 从启动线程到提交任务，再到读取和转换异步结果。 */
public final class ThreadBasicsLesson {
    private static final int TIMEOUT_SECONDS = 5;

    private static final class ExampleThread extends Thread {
        private Thread ranOn;

        ExampleThread() {
            super("basics-thread-subclass");
        }

        @Override
        public void run() {
            // 记录实际执行 run() 的线程。主线程在 join 成功后读取这个字段。
            ranOn = Thread.currentThread();
        }
    }

    public static void threads() throws Exception {
        System.out.println("--- Thread 基础：继承 Thread、Runnable、Callable + FutureTask ---");
        Duration timeout = Duration.ofSeconds(TIMEOUT_SECONDS);
        Thread caller = Thread.currentThread();

        // 方式一：继承 Thread，把任务写在重写的 run() 方法中。
        ExampleThread subclass = new ExampleThread();
        subclass.run(); // 普通方法调用，在当前线程执行，线程对象仍处于 NEW 状态。
        check("直接调用 run() 在调用方线程执行",
                subclass.ranOn == caller && subclass.getState() == Thread.State.NEW, subclass.ranOn.getName());
        subclass.start(); // 启动新线程，由 JVM 在新线程里调用 run()。
        check("start() 后由新线程执行 run()", subclass.join(timeout) && subclass.ranOn == subclass,
                subclass.getName());

        // 方式二：先声明 Runnable，再把任务传给 Thread。Runnable.run() 的返回类型是 void。
        AtomicReference<Thread> runnableWorker = new AtomicReference<>();
        Runnable action = () -> runnableWorker.set(Thread.currentThread());
        Thread runnableThread = new Thread(action, "basics-thread-runnable");
        runnableThread.start();
        check("Thread(Runnable) 在新线程执行任务",
                runnableThread.join(timeout) && runnableWorker.get() == runnableThread, runnableThread.getName());

        // 方式三：Callable.call() 可以返回值，也允许抛出受检异常。
        Callable<Integer> calculation = () -> 6 * 7;
        // Thread 接收 Runnable。FutureTask 同时提供 Runnable 的执行入口和 Future 的结果接口。
        FutureTask<Integer> task = new FutureTask<>(calculation);
        Thread callableThread = new Thread(task, "basics-thread-callable");
        callableThread.start();
        int result = task.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        check("Callable 经 FutureTask 返回结果", callableThread.join(timeout) && result == 42, result);
    }

    public static void threadPool() throws Exception {
        System.out.println("--- 线程池基础：创建线程池、execute、submit、get ---");
        List<String> events = new ArrayList<>();

        // 固定大小为 1，便于观察同一个工作线程依次执行任务。离开 try 时自动关闭线程池。
        try (ExecutorService pool = Executors.newFixedThreadPool(1)) {
            Runnable action = () -> events.add("execute");
            pool.execute(action); // execute 接收 Runnable，返回类型是 void。

            Runnable anotherAction = () -> events.add("submit");
            Future<?> completion = pool.submit(anotherAction);
            // 提交 Runnable 也会得到 Future，成功时 get() 返回 null。
            Object noResult = completion.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            check("submit(Runnable) 可以等待完成", noResult == null, noResult);

            Callable<Integer> calculation = () -> events.size();
            Future<Integer> result = pool.submit(calculation);
            int count = result.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            check("submit(Callable) 返回任务结果", count == 2, count);
            check("单个工作线程依次运行任务", events.equals(List.of("execute", "submit")), events);
        }
    }

    public static void futures() throws Exception {
        System.out.println("--- Future 基础：Future、FutureTask、CompletableFuture ---");

        try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
            // Future 是结果接口。submit 提交任务并返回一个可用于等待结果的 Future。
            Callable<Integer> calculation = () -> 21;
            Future<Integer> submitted = pool.submit(calculation);
            int first = submitted.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            check("Future.get() 取得已提交任务的结果", first == 21, first);

            // 也可以先创建 FutureTask，再通过 execute 执行它，用原来的对象取结果。
            FutureTask<Integer> explicitTask = new FutureTask<>(() -> 6 * 7);
            pool.execute(explicitTask);
            int second = explicitTask.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            check("FutureTask 同一个对象可以执行和取结果", second == 42, second);

            // supplyAsync 把有返回值的操作提交到指定线程池。
            CompletableFuture<Integer> source = CompletableFuture.supplyAsync(() -> 21, pool);
            // thenApply 注册结果转换。source 成功后，将它的值乘 2，生成一个新阶段。
            CompletableFuture<Integer> doubled = source.thenApply(value -> value * 2);
            int third = doubled.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            check("CompletableFuture.thenApply 转换上一步结果", third == 42, third);
        }
    }
}
