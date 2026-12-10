package com.kuma.cloud.lab.javacore.jvm;

import java.lang.ref.Cleaner;
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用计数器模拟句柄分配，验证 Cleaner 的显式清理与重复关闭。 */
public final class CleanerLesson {
    private static final Cleaner CLEANER = Cleaner.create();

    private CleanerLesson() {}

    public static void main(String[] args) {
        var openSlots = new AtomicInteger();
        var first = new Slot(openSlots);
        try (var second = new Slot(openSlots)) {
            check("两个实例各自占用一个槽位", openSlots.get() == 2, openSlots.get());
            first.close();
            check("显式关闭之后立即释放一个槽位", openSlots.get() == 1, openSlots.get());

            first.close();
            check("重复关闭不会再次运行该实例的清理动作", openSlots.get() == 1, openSlots.get());
        } finally {
            first.close();
        }
        check("退出作用域时自动关闭第二个实例，所有槽位已释放",
                openSlots.get() == 0, openSlots.get());
    }

    static final class Slot implements AutoCloseable {
        private final Cleaner.Cleanable cleanable;

        Slot(AtomicInteger openSlots) {
            openSlots.incrementAndGet();
            cleanable = CLEANER.register(this, new ReleaseSlot(openSlots));
        }

        @Override
        public void close() {
            cleanable.clean();
        }
    }

    // 静态嵌套类型只持有清理所需的状态，避免把要回收的 Slot 保留在对象图中。
    private record ReleaseSlot(AtomicInteger openSlots) implements Runnable {
        @Override
        public void run() {
            openSlots.decrementAndGet();
        }
    }
}
