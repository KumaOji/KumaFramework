package com.kuma.cloud.lab.javacore.jvm;

import org.openjdk.jol.info.ClassLayout;
import org.openjdk.jol.vm.VM;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 JOL 连续观察同一对象在计算身份哈希和加锁前后的对象头。 */
public final class MarkWordLesson {
    // 用 int、long 和对象引用一起观察字段偏移、引用大小及填充。
    private static final class Payload { int count = 42; long timestamp = 7; Object reference = new Object(); }

    public static void run() {
        System.out.println("--- Mark Word：同一对象 fresh -> hash -> synchronized -> released ---");
        System.out.println("java=" + System.getProperty("java.version") + ", vm=" + System.getProperty("java.vm.name"));
        // 打印 JOL 探测到的 JVM 布局设置。读后面的偏移和大小时要结合这些信息。
        System.out.println(VM.current().details());
        Object target = new Object();
        // 先取刚创建时的布局快照。默认 toString() 可能触发身份哈希，影响这个快照。
        System.out.println("fresh\n" + ClassLayout.parseInstance(target).toPrintable());
        // 计算对象的身份哈希，再取一次快照，比较同一对象的 Mark Word。
        int identity = System.identityHashCode(target);
        System.out.println("identityHashCode=" + identity + "\nafter hash\n" + ClassLayout.parseInstance(target).toPrintable());
        // 进入 synchronized 后，当前线程持有 target 的监视器。此时在块内再次取快照。
        synchronized (target) {
            System.out.println("held\n" + ClassLayout.parseInstance(target).toPrintable());
            check("当前线程持锁", Thread.holdsLock(target), true);
        }
        // 退出块就释放锁。再取一次快照，并用 holdsLock 和 identityHashCode 验证状态。
        System.out.println("released\n" + ClassLayout.parseInstance(target).toPrintable());
        check("解锁后 identity hash 稳定", System.identityHashCode(target) == identity && !Thread.holdsLock(target), identity);
        // 观察另一种对象。instanceSize() 给出 Payload 实例本身的大小，包含引用槽所占空间。
        ClassLayout payload = ClassLayout.parseInstance(new Payload());
        System.out.println("字段/引用/对齐\n" + payload.toPrintable());
        check("对象大小为实际观测值", payload.instanceSize() > 0, payload.instanceSize());
        System.out.println("不固定头部字节数/锁位/锁升级路径；布局受压缩对象头、压缩指针、对齐及 JVM 实现影响。"
                + "JDK25 不演示偏向锁；JOL 0.17 对新 JVM 的解析能力有限，以运行时输出及警告为准。");
    }
}
