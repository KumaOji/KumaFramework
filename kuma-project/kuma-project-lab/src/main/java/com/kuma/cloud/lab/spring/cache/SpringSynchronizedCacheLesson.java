package com.kuma.cloud.lab.spring.cache;

import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 用两个同键请求对照同步加载成功与首次加载失败。 */
public final class SpringSynchronizedCacheLesson {
    private static final String CACHE_NAME = "courseTitles";
    private static final String JAVA = "java";

    private SpringSynchronizedCacheLesson() {}

    public static void main(String[] args) throws Exception {
        checkConcurrentLoading(false);
        checkConcurrentLoading(true);
    }

    private static void checkConcurrentLoading(boolean failFirstLoad) throws Exception {
        var activity = new Activity(failFirstLoad);
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(Activity.class, () -> activity);
            context.register(LessonBeans.class);
            context.refresh();
            var catalog = context.getBean(Catalog.class);
            int expectedLoads = failFirstLoad ? 2 : 1;
            workers(2, pool -> {
                var first = pool.submit(() -> catalog.title(JAVA));
                Future<String> second;
                try {
                    // 先确定第一个请求进入源加载，再让第二个同键请求到达缓存。
                    await(activity.loadStarted);
                    second = pool.submit(() -> catalog.title(JAVA));
                    await(activity.cacheLookups);
                    check("两个同键查询都已到达缓存，只有一个进入源加载",
                            activity.sourceReads.get() == 1 && !first.isDone() && !second.isDone(),
                            activity.sourceReads.get());
                } finally {
                    activity.releaseLoad.countDown();
                }
                if (failFirstLoad) {
                    try {
                        get(first);
                        throw new AssertionError("第一次源加载应失败");
                    } catch (ExecutionException failure) {
                        check("第一个调用取得原始加载异常",
                                failure.getCause() == activity.loadFailure, failure.getCause());
                    }
                } else {
                    String firstResult = get(first);
                    check("首次源加载成功时，第一个调用取得结果", "course:java".equals(firstResult), firstResult);
                }
                String secondResult = get(second);
                check(failFirstLoad ? "等待中的请求重新加载成功，后续请求命中" : "两个查询共享一次加载，后续请求命中",
                        "course:java".equals(secondResult) && secondResult.equals(catalog.title(JAVA))
                                && activity.sourceReads.get() == expectedLoads,
                        List.of(secondResult, activity.sourceReads.get()));
            });
            check("另一个键使用独立的缓存项",
                    "course:spring".equals(catalog.title("spring")) && activity.sourceReads.get() == expectedLoads + 1,
                    activity.sourceReads.get());
        }
    }

    @EnableCaching
    static class LessonBeans {
        @Bean
        SimpleCacheManager cacheManager(Activity activity) {
            var manager = new SimpleCacheManager();
            manager.setCaches(List.of(new ObservedCache(activity)));
            return manager;
        }

        @Bean
        Catalog catalog(Activity activity) {
            return new Catalog(activity);
        }
    }

    private static final class Activity {
        private final boolean failFirstLoad;
        private final IllegalStateException loadFailure = new IllegalStateException("课程源暂时不可用");
        private final CountDownLatch cacheLookups = new CountDownLatch(2);
        private final CountDownLatch loadStarted = new CountDownLatch(1);
        private final CountDownLatch releaseLoad = new CountDownLatch(1);
        private final AtomicInteger sourceReads = new AtomicInteger();

        Activity(boolean failFirstLoad) {
            this.failFirstLoad = failFirstLoad;
        }
    }

    private static final class ObservedCache extends ConcurrentMapCache {
        private final Activity activity;

        ObservedCache(Activity activity) {
            super(CACHE_NAME);
            this.activity = activity;
        }

        @Override
        public <T> T get(Object key, Callable<T> loader) {
            if (JAVA.equals(key)) {
                activity.cacheLookups.countDown();
            }
            return super.get(key, loader);
        }
    }

    public static class Catalog {
        private final Activity activity;

        Catalog(Activity activity) {
            this.activity = activity;
        }

        @Cacheable(cacheNames = CACHE_NAME, sync = true)
        public String title(String key) throws InterruptedException {
            int attempt = activity.sourceReads.incrementAndGet();
            activity.loadStarted.countDown();
            await(activity.releaseLoad);
            if (activity.failFirstLoad && attempt == 1) {
                throw activity.loadFailure;
            }
            return "course:" + key;
        }
    }
}
