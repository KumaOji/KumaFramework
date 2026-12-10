package com.kuma.cloud.lab.concurrent;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.util.List;
import java.util.concurrent.CountDownLatch;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 用数组元素 VarHandle 比较 CAS 的布尔结果和比较交换返回的原值。 */
public final class VarHandleArrayLesson {
    private static final VarHandle ELEMENT = MethodHandles.arrayElementVarHandle(int[].class);

    private VarHandleArrayLesson() {}

    public static void main(String[] args) throws Exception {
        int[] slots = {0, 10};
        workers(2, pool -> {
            var start = new CountDownLatch(1);
            var first = pool.submit(() -> claim(start, slots, 1));
            var second = pool.submit(() -> claim(start, slots, 2));
            start.countDown();

            boolean firstWon = get(first);
            boolean secondWon = get(second);
            int winner = (int) ELEMENT.getVolatile(slots, 0);
            check("同一个空槽位只有一次 CAS 能成功",
                    firstWon != secondWon && winner == (firstWon ? 1 : 2), winner);
        });

        // 比较交换返回观察到的旧值，两次调用都返回 10，但只有预期值匹配的调用更新数组。
        int rejected = (int) ELEMENT.compareAndExchange(slots, 1, 9, 20);
        int accepted = (int) ELEMENT.compareAndExchange(slots, 1, 10, 20);
        int previous = (int) ELEMENT.getAndAdd(slots, 1, 5);
        check("比较交换返回见证值，getAndAdd 返回加法前的值",
                rejected == 10 && accepted == 10 && previous == 20 && slots[1] == 25,
                List.of(rejected, accepted, previous, slots[1]));
    }

    private static boolean claim(CountDownLatch start, int[] slots, int contender) throws InterruptedException {
        await(start);
        return ELEMENT.compareAndSet(slots, 0, 0, contender);
    }
}
