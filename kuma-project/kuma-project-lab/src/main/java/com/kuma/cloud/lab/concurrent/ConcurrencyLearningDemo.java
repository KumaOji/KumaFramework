package com.kuma.cloud.lab.concurrent;

import com.kuma.cloud.lab.concurrent.lock.LockExperiments;

/** Independent JVM entry; every wait is bounded and every executor is shut down. */
public final class ConcurrencyLearningDemo {
    private ConcurrencyLearningDemo() {}

    public static void main(String[] args) throws Exception {
        String lesson = args.length == 0 ? "all" : args[0];
        switch (lesson) {
            case "monitor" -> LockExperiments.monitor();
            case "reentrant" -> LockExperiments.reentrant();
            case "readwrite" -> LockExperiments.readWrite();
            case "stamped" -> LockExperiments.stamped();
            case "semaphore" -> LockExperiments.semaphore();
            case "waitnotify" -> LockExperiments.waitNotify();
            case "deadlock" -> LockExperiments.deadlock();
            case "atomic" -> ConcurrentExperiments.atomic();
            case "coordination" -> ConcurrentExperiments.coordination();
            case "queue" -> ConcurrentExperiments.queue();
            case "future" -> ConcurrentExperiments.future();
            case "threadlocal" -> ConcurrentExperiments.threadLocal();
            case "locks" -> locks();
            case "concurrency" -> concurrency();
            case "all" -> { locks(); concurrency(); }
            default -> throw new IllegalArgumentException("Choose all|locks|concurrency|monitor|reentrant|readwrite|stamped|semaphore|waitnotify|deadlock|atomic|coordination|queue|future|threadlocal");
        }
        System.out.println("Java concurrency: " + lesson + " passed");
    }

    private static void locks() throws Exception {
        LockExperiments.monitor();
        LockExperiments.reentrant();
        LockExperiments.readWrite();
        LockExperiments.stamped();
        LockExperiments.semaphore();
        LockExperiments.waitNotify();
        LockExperiments.deadlock();
    }

    private static void concurrency() throws Exception {
        ConcurrentExperiments.atomic();
        ConcurrentExperiments.coordination();
        ConcurrentExperiments.queue();
        ConcurrentExperiments.future();
        ConcurrentExperiments.threadLocal();
    }
}
