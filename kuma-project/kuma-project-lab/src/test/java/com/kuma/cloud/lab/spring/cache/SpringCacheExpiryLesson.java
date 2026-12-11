package com.kuma.cloud.lab.spring.cache;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用可控 ticker 对照 Spring 缓存的写入过期与访问过期策略。 */
public final class SpringCacheExpiryLesson {
    private static final String AFTER_WRITE = "afterWrite";
    private static final String AFTER_ACCESS = "afterAccess";
    private static final Duration TTL = Duration.ofSeconds(5);

    private SpringCacheExpiryLesson() {}

    @EnableCaching
    static class LessonBeans {
        @Bean
        AtomicLong tickerNanos() {
            return new AtomicLong();
        }

        @Bean
        SimpleCacheManager cacheManager(AtomicLong tickerNanos) {
            var manager = new SimpleCacheManager();
            var writeCache = Caffeine.newBuilder().ticker(tickerNanos::get).expireAfterWrite(TTL).build();
            var accessCache = Caffeine.newBuilder().ticker(tickerNanos::get).expireAfterAccess(TTL).build();
            manager.setCaches(List.of(new CaffeineCache(AFTER_WRITE, writeCache),
                    new CaffeineCache(AFTER_ACCESS, accessCache)));
            return manager;
        }

        @Bean
        Catalog catalog() {
            return new Catalog();
        }
    }

    public static class Catalog {
        private int writeReads;
        private int accessReads;

        @Cacheable(AFTER_WRITE)
        public String byWrite(String title) {
            return title + "#" + ++writeReads;
        }

        @Cacheable(AFTER_ACCESS)
        public String byAccess(String title) {
            return title + "#" + ++accessReads;
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            var ticker = context.getBean(AtomicLong.class);
            var catalog = context.getBean(Catalog.class);
            String write = catalog.byWrite("Java");
            String access = catalog.byAccess("Java");

            // 只推进缓存使用的时钟，两种策略使用同样的写入和访问时间。
            ticker.set(Duration.ofSeconds(4).toNanos());
            check("第 4 秒，两种策略仍命中首次加载",
                    write.equals("Java#1") && access.equals("Java#1")
                            && catalog.byWrite("Java").equals(write) && catalog.byAccess("Java").equals(access),
                    List.of(write, access));

            ticker.set(TTL.toNanos());
            String writeAtDeadline = catalog.byWrite("Java");
            String accessAtDeadline = catalog.byAccess("Java");
            check("第 5 秒，按写入计时的缓存重载，按访问计时的缓存仍命中",
                    writeAtDeadline.equals("Java#2") && accessAtDeadline.equals(access),
                    List.of(writeAtDeadline, accessAtDeadline));

            ticker.set(Duration.ofSeconds(10).toNanos());
            String idle = catalog.byAccess("Java");
            check("按访问计时的条目空闲满 5 秒后才重载", idle.equals("Java#2"), idle);
        }
    }
}
