package com.kuma.cloud.lab.spring.transaction;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.ConnectionHolder;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.until;

/** 观察 JDBC 事务到期后下一条语句的失败和整笔回滚。 */
public final class SpringTransactionTimeoutLesson {
    private static final String INSERT = "INSERT INTO lesson_timeout VALUES (?)";
    private static final String READ = "SELECT id FROM lesson_timeout ORDER BY id";

    private SpringTransactionTimeoutLesson() {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE lesson_timeout (id INT PRIMARY KEY)");
            jdbc.update(INSERT, 1);

            var manager = new DataSourceTransactionManager(database);
            var timed = new TransactionTemplate(manager);
            timed.setTimeout(2);
            var timedUpdateRejected = new AtomicBoolean();
            try {
                timed.executeWithoutResult(status -> {
                    jdbc.update(INSERT, 2);
                    var visible = jdbc.queryForList(READ, Integer.class);
                    check("事务到期前可以看到未提交的记录", visible.equals(List.of(1, 2)), visible);

                    var holder = (ConnectionHolder) TransactionSynchronizationManager.getResource(database);
                    long deadline = holder.getDeadline().getTime();
                    // 等框架记录的截止时间到达，再让 JdbcTemplate 应用事务的剩余时间。
                    try {
                        until(() -> System.currentTimeMillis() >= deadline);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw new IllegalStateException("等待事务截止时间时被中断", interrupted);
                    }
                    try {
                        jdbc.update(INSERT, 3);
                    } catch (TransactionTimedOutException timeout) {
                        timedUpdateRejected.set(true);
                        throw timeout;
                    }
                });
                throw new IllegalStateException("截止时间后的 JDBC 操作应报告超时");
            } catch (TransactionTimedOutException expected) {
                List<Integer> remaining = jdbc.queryForList(READ, Integer.class);
                check("超时回滚事务内的写入，先前已提交的记录仍在",
                        timedUpdateRejected.get() && remaining.equals(List.of(1))
                                && !TransactionSynchronizationManager.hasResource(database),
                        List.of(timedUpdateRejected.get(), remaining));
            }

            new TransactionTemplate(manager).executeWithoutResult(status -> jdbc.update(INSERT, 4));
            List<Integer> recovered = jdbc.queryForList(READ, Integer.class);
            check("新事务可正常提交", recovered.equals(List.of(1, 4)), recovered);
        } finally {
            database.shutdown();
        }
    }
}
