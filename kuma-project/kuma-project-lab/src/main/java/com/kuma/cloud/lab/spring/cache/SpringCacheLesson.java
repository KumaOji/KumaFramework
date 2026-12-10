package com.kuma.cloud.lab.spring.cache;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;

import java.util.HashMap;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 Spring 缓存代理练习命中、键失效和写入缓存。 */
public final class SpringCacheLesson {
    private static final String TITLES = "titles";
    private static final String JAVA = "java";

    private SpringCacheLesson() {}

    @EnableCaching
    static class LessonBeans {
        @Bean
        ConcurrentMapCacheManager cacheManager() {
            return new ConcurrentMapCacheManager(TITLES);
        }

        @Bean
        TitleService titleService() {
            return new TitleService();
        }
    }

    public static class TitleService {
        private final Map<String, String> titles = new HashMap<>(Map.of(JAVA, "Java 基础", "spring", "Spring 基础"));
        private int storageReads;
        private int putAttempts;

        @Cacheable(TITLES)
        public String lookup(String id) {
            storageReads++;
            return titles.get(id);
        }

        public void updateWithoutEviction(String id, String title) {
            titles.put(id, title);
        }

        // 更新方法有两个参数。指定以第一个参数为键，才能和单参数 lookup 使用的键一致。
        @CacheEvict(cacheNames = TITLES, key = "#p0")
        public void update(String id, String title) {
            titles.put(id, title);
        }

        @CachePut(cacheNames = TITLES, key = "#p0", unless = "#result == null")
        public String refresh(String id, String title) {
            putAttempts++;
            if (title.isBlank()) {
                return null;
            }
            String normalized = title.strip();
            titles.put(id, normalized);
            return normalized;
        }

        public int storageReads() {
            return storageReads;
        }

        public int putAttempts() {
            return putAttempts;
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            TitleService catalog = context.getBean(TitleService.class);
            String first = catalog.lookup(JAVA);
            String second = catalog.lookup(JAVA);
            String spring = catalog.lookup("spring");
            check("同键重复查找命中缓存，另一个键会读取存储",
                    first.equals("Java 基础") && second.equals(first) && spring.equals("Spring 基础")
                            && catalog.storageReads() == 2, catalog.storageReads());

            // 只更新存储时，已有缓存仍保存旧值，随后会读到过期标题。
            catalog.updateWithoutEviction(JAVA, "Java 新版");
            String stale = catalog.lookup(JAVA);
            check("写操作遗漏失效时仍读到旧值", stale.equals("Java 基础") && catalog.storageReads() == 2, stale);

            catalog.update(JAVA, "Java 进阶");
            String fresh = catalog.lookup(JAVA);
            catalog.lookup("spring");
            check("失效后重新读取新值，其他键仍然命中",
                    fresh.equals("Java 进阶") && catalog.storageReads() == 3, fresh + " / 读取 " + catalog.storageReads() + " 次");

            String returned = catalog.refresh(JAVA, "  Java 25  ");
            String cached = catalog.lookup(JAVA);
            check("CachePut 在已有缓存时仍执行方法，并将返回值写入同一个键",
                    "Java 25".equals(returned) && returned.equals(cached)
                            && catalog.putAttempts() == 1 && catalog.storageReads() == 3, cached);

            String ignored = catalog.refresh(JAVA, " ");
            String retained = catalog.lookup(JAVA);
            check("unless 根据返回值阻止写缓存，方法已经执行，原缓存项仍有效",
                    ignored == null && "Java 25".equals(retained)
                            && catalog.putAttempts() == 2 && catalog.storageReads() == 3, retained);
        }
    }
}
