package com.kuma.cloud.lab.javacore.jvm;

import com.kuma.cloud.lab.concurrent.pool.PoolExperiments;

/** 用命令行选择类加载、内存、CPU 和线程池实验，可直接用 main 启动。 */
public final class RuntimeLearningDemo {
    private RuntimeLearningDemo() {}

    public static void main(String[] args) throws Exception {
        // 既可以用 memory 等参数运行一组，也可以用 memory-lifetime 等参数直达单项。
        String lesson = args.length == 0 ? "all" : args[0];
        switch (lesson) {
            case "loader-failure" -> LoaderExperiments.failure();
            case "loader-identity" -> LoaderExperiments.identity();
            case "loader-context" -> LoaderExperiments.context();
            case "memory-regions" -> MemoryExperiments.regions();
            case "memory-retention" -> MemoryExperiments.retention();
            case "memory-lifetime" -> MemoryExperiments.lifetime();
            case "cpu-time" -> CpuExperiments.time();
            case "cpu-parallel" -> CpuExperiments.parallel();
            case "cpu-states" -> CpuExperiments.states();
            case "pool-growth" -> PoolExperiments.growth();
            case "pool-shutdown" -> PoolExperiments.shutdown();
            case "pool-virtual" -> PoolExperiments.virtual();
            case "classloading" -> classloading();
            case "memory" -> memory();
            case "cpu" -> cpu();
            case "threadpool" -> threadpool();
            case "all" -> { classloading(); memory(); cpu(); threadpool(); }
            default -> throw new IllegalArgumentException("Choose all|classloading|memory|cpu|threadpool or a lesson listed in runtime-resource-labs.md");
        }
        System.out.println("Java runtime: " + lesson + " passed");
    }

    private static void classloading() throws Exception { LoaderExperiments.failure(); LoaderExperiments.identity(); LoaderExperiments.context(); }
    private static void memory() throws Exception { MemoryExperiments.regions(); MemoryExperiments.retention(); MemoryExperiments.lifetime(); }
    private static void cpu() throws Exception { CpuExperiments.time(); CpuExperiments.parallel(); CpuExperiments.states(); }
    private static void threadpool() throws Exception { PoolExperiments.growth(); PoolExperiments.shutdown(); PoolExperiments.virtual(); }
}
