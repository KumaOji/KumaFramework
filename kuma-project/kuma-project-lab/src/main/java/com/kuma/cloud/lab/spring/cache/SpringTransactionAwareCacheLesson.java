package com.kuma.cloud.lab.spring.cache;

import org.springframework.cache.Cache;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照事务感知缓存的延迟操作与立即写入、失效操作。 */
public final class SpringTransactionAwareCacheLesson {
    private static final String KEY = "java";
    private static final String PREVIEW = "preview";
    private static final String PREVIEW_TITLE = "预览标题";

    private SpringTransactionAwareCacheLesson() {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE courses (code VARCHAR(20) PRIMARY KEY, title VARCHAR(80))");
            jdbc.update("INSERT INTO courses VALUES (?, ?)", KEY, "Java 旧版");
            var backing = new ConcurrentMapCacheManager("courses");
            var manager = new TransactionAwareCacheManagerProxy(backing);
            var cache = Objects.requireNonNull(manager.getCache("courses"));
            cache.put(KEY, "Java 旧版");
            var transaction = new TransactionTemplate(new DataSourceTransactionManager(database));

            transaction.executeWithoutResult(status -> {
                jdbc.update("UPDATE courses SET title = ? WHERE code = ?", "Java 新版", KEY);
                cache.put(KEY, "Java 新版");
                String stored = title(jdbc);
                String cached = cache.get(KEY, String.class);
                check("提交前数据库事务内能读到更新，缓存仍提供旧值",
                        "Java 新版".equals(stored) && "Java 旧版".equals(cached), List.of(stored, cached));
            });
            String committed = cache.get(KEY, String.class);
            check("提交后缓存和数据库都能读到新版",
                    "Java 新版".equals(committed) && committed.equals(title(jdbc)), committed);

            transaction.executeWithoutResult(status -> {
                jdbc.update("UPDATE courses SET title = ? WHERE code = ?", "Java 草稿", KEY);
                cache.put(KEY, "Java 草稿");
                status.setRollbackOnly();
            });
            String retained = cache.get(KEY, String.class);
            check("回滚时数据库和缓存都保留已提交的版本",
                    "Java 新版".equals(retained) && retained.equals(title(jdbc)), retained);

            transaction.executeWithoutResult(status -> {
                var existing = cache.putIfAbsent(PREVIEW, PREVIEW_TITLE);
                check("putIfAbsent 立即返回状态并写入缓存",
                        existing == null && PREVIEW_TITLE.equals(cache.get(PREVIEW, String.class)),
                        cache.get(PREVIEW, String.class));
                status.setRollbackOnly();
            });
            check("回滚不会撤销已经立即执行的 putIfAbsent",
                    PREVIEW_TITLE.equals(cache.get(PREVIEW, String.class)), cache.get(PREVIEW, String.class));

            checkEvictionBoundaries(cache, transaction, committed);
        } finally {
            database.shutdown();
        }
    }

    private static void checkEvictionBoundaries(Cache cache, TransactionTemplate transaction, String committed) {
        var filled = List.of(committed, PREVIEW_TITLE);
        var onlyCourse = Arrays.asList(committed, null);
        List<String> empty = Arrays.asList(null, null);

        transaction.executeWithoutResult(status -> {
            cache.evict(KEY);
            boolean removed = cache.evictIfPresent(PREVIEW);
            var entries = cachedTitles(cache);
            check("evict 延迟到提交，evictIfPresent 立即删除并报告原先存在",
                    removed && entries.equals(onlyCourse), entries);
            status.setRollbackOnly();
        });
        var afterRollback = cachedTitles(cache);
        check("回滚跳过待提交的 evict，立即删除的预览标题仍然缺失",
                afterRollback.equals(onlyCourse), afterRollback);

        cache.put(PREVIEW, PREVIEW_TITLE);
        transaction.executeWithoutResult(status -> {
            cache.clear();
            var entries = cachedTitles(cache);
            check("clear 在事务提交前仍能读到两条缓存项", entries.equals(filled), entries);
        });
        var afterCommit = cachedTitles(cache);
        check("提交后 clear 移除全部缓存项", afterCommit.equals(empty), afterCommit);

        cache.put(KEY, committed);
        cache.put(PREVIEW, PREVIEW_TITLE);
        transaction.executeWithoutResult(status -> {
            boolean invalidated = cache.invalidate();
            var entries = cachedTitles(cache);
            check("invalidate 立即移除全部缓存项并报告此前非空",
                    invalidated && entries.equals(empty), entries);
            status.setRollbackOnly();
        });
        var afterInvalidationRollback = cachedTitles(cache);
        check("事务回滚后，立即失效的缓存项仍然缺失",
                afterInvalidationRollback.equals(empty), afterInvalidationRollback);
    }

    private static List<String> cachedTitles(Cache cache) {
        return Arrays.asList(cache.get(KEY, String.class), cache.get(PREVIEW, String.class));
    }

    private static String title(JdbcTemplate jdbc) {
        return jdbc.queryForObject("SELECT title FROM courses WHERE code = ?", String.class, KEY);
    }
}
