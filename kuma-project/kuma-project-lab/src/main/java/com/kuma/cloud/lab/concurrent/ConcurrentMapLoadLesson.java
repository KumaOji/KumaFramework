package com.kuma.cloud.lab.concurrent;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照并发查找再写入和按键原子加载。 */
public final class ConcurrentMapLoadLesson {
    private static final String KEY = "java";

    private ConcurrentMapLoadLesson() {}

    private record Index(int loadNumber) {}

    public static void main(String[] args) throws Exception {
        workers(2, pool -> {
            var cache = new ConcurrentHashMap<String, Index>();
            var loads = new AtomicInteger();
            var missed = new CountDownLatch(2);
            Callable<Index> separateLookup = () -> {
                Index found = cache.get(KEY);
                if (found != null) {
                    return found;
                }
                // 两个调用都确认缓存缺失后，才允许任何一个调用构建并写入索引。
                missed.countDown();
                await(missed);
                Index loaded = new Index(loads.incrementAndGet());
                cache.put(KEY, loaded);
                return loaded;
            };

            var first = pool.submit(separateLookup);
            var second = pool.submit(separateLookup);
            Index left = get(first);
            Index right = get(second);
            check("把 get 和 put 分开时，同一个键可以加载两次",
                    loads.get() == 2 && left != right && cache.size() == 1,
                    List.of(left, right, cache.get(KEY)));

            cache.clear();
            loads.set(0);
            var ready = new CountDownLatch(2);
            Callable<Index> atomicLookup = () -> {
                ready.countDown();
                await(ready);
                return cache.computeIfAbsent(KEY, ignored -> new Index(loads.incrementAndGet()));
            };

            first = pool.submit(atomicLookup);
            second = pool.submit(atomicLookup);
            left = get(first);
            right = get(second);
            check("computeIfAbsent 只执行一次成功加载，两个调用共享同一对象",
                    loads.get() == 1 && left == right && left == cache.get(KEY), List.of(left, right, loads.get()));

            Index unavailable = cache.computeIfAbsent("spring", ignored -> null);
            check("加载返回 null 时不会记录映射，后续仍可以再次加载",
                    unavailable == null && !cache.containsKey("spring"), cache.keySet());

            var loadFailure = new IllegalStateException("索引源暂时不可用");
            try {
                cache.computeIfAbsent("spring", ignored -> {
                    throw loadFailure;
                });
                throw new AssertionError("加载失败应传播原始异常");
            } catch (IllegalStateException failure) {
                check("加载抛出异常后，同一个键仍没有映射",
                        failure == loadFailure && !cache.containsKey("spring"), cache.keySet());
            }
            Index recovered = cache.computeIfAbsent("spring", ignored -> new Index(loads.incrementAndGet()));
            check("源恢复后可为原来缺失的键建立映射",
                    recovered == cache.get("spring") && recovered.loadNumber() == 2, recovered);
        });
    }
}
