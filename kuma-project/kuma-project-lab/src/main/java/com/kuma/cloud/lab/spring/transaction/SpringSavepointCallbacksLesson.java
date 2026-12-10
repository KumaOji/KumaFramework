package com.kuma.cloud.lab.spring.transaction;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.transaction.TransactionDefinition.PROPAGATION_NESTED;

/** 用 H2 实测保存点回滚与外层事务生命周期的回调区别。 */
public final class SpringSavepointCallbacksLesson {
    private SpringSavepointCallbacksLesson() {}

    private static final class Trace implements TransactionSynchronization {
        private final List<String> steps = new ArrayList<>();
        private Object saved;

        @Override
        public void savepoint(Object savepoint) {
            saved = savepoint;
            steps.add("savepoint");
        }

        @Override
        public void savepointRollback(Object savepoint) {
            steps.add(saved == savepoint ? "rollback-savepoint" : "wrong-savepoint");
        }

        @Override
        public void beforeCommit(boolean readOnly) {
            steps.add("before-commit");
        }

        @Override
        public void beforeCompletion() {
            steps.add("before-completion");
        }

        @Override
        public void afterCommit() {
            steps.add("after-commit");
        }

        @Override
        public void afterCompletion(int status) {
            steps.add("completion=" + status);
        }
    }

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE lesson_steps (id INT PRIMARY KEY)");
            var manager = new DataSourceTransactionManager(database);
            var outer = new TransactionTemplate(manager);
            var nested = new TransactionTemplate(manager);
            nested.setPropagationBehavior(PROPAGATION_NESTED);
            var committed = new Trace();
            outer.executeWithoutResult(status -> {
                TransactionSynchronizationManager.registerSynchronization(committed);
                jdbc.update("INSERT INTO lesson_steps VALUES (1)");
                nested.executeWithoutResult(inner -> {
                    jdbc.update("INSERT INTO lesson_steps VALUES (2)");
                    inner.setRollbackOnly();
                });
                // NESTED 回滚到保存点，外层仍活动，只有外层退出时才会触发事务完成回调。
                check("内层回滚后只有保存点相关回调",
                        committed.steps.equals(List.of("savepoint", "rollback-savepoint")), committed.steps);
                jdbc.update("INSERT INTO lesson_steps VALUES (3)");
            });
            List<Integer> persisted = jdbc.queryForList("SELECT id FROM lesson_steps ORDER BY id", Integer.class);
            check("外层提交的回调完整，内层插入的 2 未落库",
                    persisted.equals(List.of(1, 3)) && committed.steps.equals(List.of("savepoint", "rollback-savepoint",
                            "before-commit", "before-completion", "after-commit",
                            "completion=" + TransactionSynchronization.STATUS_COMMITTED)),
                    List.of(persisted, committed.steps));

            var rolledBack = new Trace();
            outer.executeWithoutResult(status -> {
                TransactionSynchronizationManager.registerSynchronization(rolledBack);
                jdbc.update("INSERT INTO lesson_steps VALUES (4)");
                status.setRollbackOnly();
            });
            check("外层回滚执行完成回调，但不执行提交回调",
                    rolledBack.steps.equals(List.of("before-completion", "completion=" + TransactionSynchronization.STATUS_ROLLED_BACK))
                            && jdbc.queryForList("SELECT id FROM lesson_steps ORDER BY id", Integer.class).equals(persisted),
                    rolledBack.steps);
        } finally {
            database.shutdown();
        }
    }
}
