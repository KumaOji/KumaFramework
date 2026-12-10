package com.kuma.cloud.lab.spring.cache;

import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.Objects;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照事务感知缓存的延迟写入与必须立即返回结果的操作。 */
public final class SpringTransactionAwareCacheLesson {
    private static final String KEY = "java";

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
                var existing = cache.putIfAbsent("preview", "预览标题");
                check("putIfAbsent 立即返回状态并写入缓存",
                        existing == null && "预览标题".equals(cache.get("preview", String.class)),
                        cache.get("preview", String.class));
                status.setRollbackOnly();
            });
            check("回滚不会撤销已经立即执行的 putIfAbsent",
                    "预览标题".equals(cache.get("preview", String.class)), cache.get("preview", String.class));
        } finally {
            database.shutdown();
        }
    }

    private static String title(JdbcTemplate jdbc) {
        return jdbc.queryForObject("SELECT title FROM courses WHERE code = ?", String.class, KEY);
    }
}
