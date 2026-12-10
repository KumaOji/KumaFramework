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
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 将两个同键请求保持在缓存内，验证它们共享一次同步加载。 */
public final class SpringSynchronizedCacheLesson {
    private static final String CACHE_NAME = "courseTitles";
    private static final String JAVA = "java";

    private SpringSynchronizedCacheLesson() {}

    public static void main(String[] args) throws Exception {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            var activity = context.getBean(Activity.class);
            var catalog = context.getBean(Catalog.class);
            workers(2, pool -> {
                var first = pool.submit(() -> catalog.title(JAVA));
                var second = pool.submit(() -> catalog.title(JAVA));
                try {
                    // 等到两个请求都进入缓存，同时源加载尚未放行。
                    await(activity.cacheLookups);
                    await(activity.loadStarted);
                    check("两个同键查询都已到达缓存，只有一个进入源加载",
                            activity.sourceReads.get() == 1 && !first.isDone() && !second.isDone(),
                            activity.sourceReads.get());
                } finally {
                    activity.releaseLoad.countDown();
                }
                var results = List.of(get(first), get(second));
                check("两个查询共享加载结果，之后读取同键也命中",
                        results.equals(List.of("course:java", "course:java"))
                                && "course:java".equals(catalog.title(JAVA)) && activity.sourceReads.get() == 1, results);
            });
            check("另一个键使用独立的缓存项",
                    "course:spring".equals(catalog.title("spring")) && activity.sourceReads.get() == 2,
                    activity.sourceReads.get());
        }
    }

    @EnableCaching
    static class LessonBeans {
        @Bean
        Activity activity() {
            return new Activity();
        }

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
        private final CountDownLatch cacheLookups = new CountDownLatch(2);
        private final CountDownLatch loadStarted = new CountDownLatch(1);
        private final CountDownLatch releaseLoad = new CountDownLatch(1);
        private final AtomicInteger sourceReads = new AtomicInteger();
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
            activity.sourceReads.incrementAndGet();
            activity.loadStarted.countDown();
            await(activity.releaseLoad);
            return "course:" + key;
        }
    }
}
