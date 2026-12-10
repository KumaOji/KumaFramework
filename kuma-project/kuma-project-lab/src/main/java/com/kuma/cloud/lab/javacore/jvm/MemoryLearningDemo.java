package com.kuma.cloud.lab.javacore.jvm;

import com.kuma.cloud.lab.concurrent.lock.LockLearningDemo;

/** 从锁与线程可见性开始，再依次观察 JMM 和 JVM 内存区域。 */
public final class MemoryLearningDemo {
    private MemoryLearningDemo() { }

    public static void main(String[] args) throws Exception {
        // 先运行锁实验，再用 JMM 两组样例解释顺序，最后观察对象与内存区域。
        LockLearningDemo.main(new String[0]);
        JmmLesson.run();
        JvmMemoryLesson.run();
        System.out.println("全部 Java 内存实验通过；Linux 实验见 scripts/run-linux-memory-lab.sh。");
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
