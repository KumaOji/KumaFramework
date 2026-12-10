package com.kuma.cloud.lab.javacore.jvm;

import java.lang.ref.Reference;
import java.lang.ref.ReferenceQueue;
import java.lang.ref.WeakReference;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 手动对照弱引用的清除和入队，避免依赖垃圾回收时机。 */
public final class ReferenceQueueLesson {
    private ReferenceQueueLesson() {}

    public static void main(String[] args) {
        Object lesson = new Object();
        var queue = new ReferenceQueue<Object>();
        var cleared = new WeakReference<>(lesson, queue);
        var enqueued = new WeakReference<>(lesson, queue);
        try {
            cleared.clear();
            check("clear 清除弱引用，引用队列仍为空",
                    cleared.get() == null && queue.poll() == null && enqueued.get() == lesson, cleared.get());

            boolean added = enqueued.enqueue();
            Reference<?> removed = queue.poll();
            check("enqueue 清除弱引用并入队，队列交回的是引用对象",
                    added && enqueued.get() == null && removed == enqueued && queue.poll() == null,
                    removed == enqueued);
        } finally {
            // 让原对象在整个实验内都保持强可达，入队完全由显式调用触发。
            Reference.reachabilityFence(lesson);
        }
    }
}
