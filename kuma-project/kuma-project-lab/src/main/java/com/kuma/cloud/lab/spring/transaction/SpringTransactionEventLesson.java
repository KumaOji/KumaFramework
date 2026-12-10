package com.kuma.cloud.lab.spring.transaction;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.event.TransactionalEventListenerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察事务提交、回滚和无事务发布时的 Spring 事件处理。 */
public final class SpringTransactionEventLesson {
    private SpringTransactionEventLesson() {}

    record OrderPlaced(String id) {}

    static final class Notifications {
        private final List<String> committed = new ArrayList<>();
        private final List<String> rolledBack = new ArrayList<>();
        private final List<String> withFallback = new ArrayList<>();

        @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
        void afterCommit(OrderPlaced event) {
            committed.add(event.id());
        }

        @TransactionalEventListener(phase = TransactionPhase.AFTER_ROLLBACK)
        void afterRollback(OrderPlaced event) {
            rolledBack.add(event.id());
        }

        @TransactionalEventListener(fallbackExecution = true)
        void afterCommitOrWithoutTransaction(OrderPlaced event) {
            withFallback.add(event.id());
        }
    }

    public static void main(String[] args) {
        // 用独立 H2 内存库执行真实提交和回滚，退出时关闭数据库。
        var database = new EmbeddedDatabaseBuilder().setType(EmbeddedDatabaseType.H2).generateUniqueName(true).build();
        try (var context = new AnnotationConfigApplicationContext()) {
            // 本课用 TransactionTemplate 管理事务。独立容器额外注册事务监听器工厂，
            // 让 @TransactionalEventListener 按事务阶段执行。常规应用可由 @EnableTransactionManagement 注册它。
            context.register(Notifications.class, TransactionalEventListenerFactory.class);
            context.refresh();
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE lesson_orders (id VARCHAR(30) PRIMARY KEY)");
            var tx = new TransactionTemplate(new DataSourceTransactionManager(database));
            var notifications = context.getBean(Notifications.class);

            tx.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO lesson_orders (id) VALUES (?)", "committed");
                context.publishEvent(new OrderPlaced("committed"));
                // 发布时事务仍在执行，所有监听器都要等事务决出结果。
                check("事务执行中尚未触发提交或回滚监听器",
                        notifications.committed.isEmpty() && notifications.rolledBack.isEmpty()
                                && notifications.withFallback.isEmpty(),
                        List.of(notifications.committed, notifications.rolledBack, notifications.withFallback));
            });
            tx.executeWithoutResult(status -> {
                jdbc.update("INSERT INTO lesson_orders (id) VALUES (?)", "rolled-back");
                context.publishEvent(new OrderPlaced("rolled-back"));
                status.setRollbackOnly();
            });
            List<String> saved = jdbc.queryForList("SELECT id FROM lesson_orders", String.class);
            check("提交和回滚分别触发对应监听器，数据库只保留已提交的订单",
                    saved.equals(List.of("committed")) && notifications.committed.equals(List.of("committed"))
                            && notifications.rolledBack.equals(List.of("rolled-back")),
                    List.of(saved, notifications.committed, notifications.rolledBack));

            // 常见误用：在事务外发布，以为事务监听器必然收到事件。默认会跳过，显式开启 fallback 才会处理。
            context.publishEvent(new OrderPlaced("without-transaction"));
            check("事务外发布仅触发启用了 fallbackExecution 的监听器",
                    notifications.committed.equals(List.of("committed"))
                            && notifications.rolledBack.equals(List.of("rolled-back"))
                            && notifications.withFallback.equals(List.of("committed", "without-transaction")),
                    notifications.withFallback);
        } finally {
            database.shutdown();
        }
    }
}
