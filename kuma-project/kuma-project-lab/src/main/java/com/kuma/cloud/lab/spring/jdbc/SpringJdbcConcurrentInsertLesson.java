package com.kuma.cloud.lab.spring.jdbc;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 用唯一键协调两个同时尝试插入的 JDBC 调用。 */
public final class SpringJdbcConcurrentInsertLesson {
    private static final String KEY = "publish-java";
    private static final String READ = "SELECT id, title FROM lesson_receipts WHERE request_key = ?";

    private SpringJdbcConcurrentInsertLesson() {}

    private record Receipt(long id, String title) {}

    private record Attempt(boolean inserted, Receipt receipt) {}

    private static final class ConflictingTitle extends RuntimeException {}

    public static void main(String[] args) throws Exception {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("""
                    CREATE TABLE lesson_receipts (
                        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        request_key VARCHAR(40) NOT NULL UNIQUE,
                        title VARCHAR(80) NOT NULL
                    )
                    """);

            workers(2, pool -> {
                var bothMissed = new CountDownLatch(2);
                Callable<Attempt> publish = () -> {
                    var existing = jdbc.queryForList(READ, KEY);
                    check("尝试插入前未查到回执", existing.isEmpty(), existing);
                    bothMissed.countDown();
                    await(bothMissed);
                    return save(jdbc, "Java");
                };

                var first = pool.submit(publish);
                var second = pool.submit(publish);
                Attempt left = get(first);
                Attempt right = get(second);
                Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM lesson_receipts", Integer.class);
                check("两个线程竞争同一唯一键，只有一行插入，双方取得同一回执",
                        left.inserted() != right.inserted() && left.receipt().equals(right.receipt())
                                && Integer.valueOf(1).equals(count),
                        List.of(left, right, count));

                try {
                    save(jdbc, "Spring");
                    throw new IllegalStateException("同一请求键不能用于不同内容");
                } catch (ConflictingTitle expected) {
                    Receipt stored = read(jdbc);
                    check("重复键但内容不同时报告冲突，原回执保持不变",
                            stored.equals(left.receipt()) && stored.title().equals("Java"), stored);
                }
            });
        } finally {
            database.shutdown();
        }
    }

    private static Attempt save(JdbcTemplate jdbc, String title) {
        boolean inserted = true;
        try {
            jdbc.update("INSERT INTO lesson_receipts (request_key, title) VALUES (?, ?)", KEY, title);
        } catch (DuplicateKeyException duplicate) {
            inserted = false;
        }
        // 本实验的单条写入使用自动提交。遇到唯一键冲突后，用后续查询读取已提交的获胜记录。
        Receipt receipt = read(jdbc);
        if (!receipt.title().equals(title)) {
            throw new ConflictingTitle();
        }
        return new Attempt(inserted, receipt);
    }

    private static Receipt read(JdbcTemplate jdbc) {
        return jdbc.queryForObject(READ, (row, index) -> new Receipt(row.getLong("id"), row.getString("title")), KEY);
    }
}
