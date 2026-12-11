package com.kuma.cloud.lab.spring.transaction;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.util.List;
import java.util.concurrent.ExecutorService;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照调用线程和工作线程里的 JDBC 查询及写入结果。 */
public final class SpringTransactionThreadLesson {
    private static final String READ_DRAFTS = "SELECT id FROM lesson_drafts ORDER BY id";
    private static final String READ_NOTES = "SELECT id FROM lesson_notes ORDER BY id";

    private SpringTransactionThreadLesson() {}

    @EnableTransactionManagement
    static class LessonBeans {
        @Bean
        JdbcTemplate jdbcTemplate(DataSource source) {
            return new JdbcTemplate(source);
        }

        @Bean
        DataSourceTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }

        @Bean
        DraftWriter draftWriter(JdbcTemplate jdbc) {
            return new DraftWriter(jdbc);
        }
    }

    public static class DraftWriter {
        private final JdbcTemplate jdbc;

        DraftWriter(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
        public void saveAndDiscard(ExecutorService worker) throws Exception {
            jdbc.update("INSERT INTO lesson_drafts VALUES (?)", 1);
            boolean transactionActive = TransactionSynchronizationManager.isActualTransactionActive();
            List<Integer> ownDrafts = jdbc.queryForList(READ_DRAFTS, Integer.class);
            check("调用线程处于事务中并读到自己的未提交草稿",
                    transactionActive && ownDrafts.equals(List.of(1)), List.of(transactionActive, ownDrafts));

            // 等待工作线程完成后才回滚，确保它读取时调用线程仍持有未提交的写入。
            get(worker.submit(() -> {
                boolean workerTransaction = TransactionSynchronizationManager.isActualTransactionActive();
                List<Integer> visibleDrafts = jdbc.queryForList(READ_DRAFTS, Integer.class);
                check("工作线程没有继承事务，也读不到未提交草稿",
                        !workerTransaction && visibleDrafts.isEmpty(), List.of(workerTransaction, visibleDrafts));
                jdbc.update("INSERT INTO lesson_notes VALUES (?)", 1);
                return null;
            }));
            throw new DiscardDraft();
        }
    }

    private static final class DiscardDraft extends RuntimeException {}

    public static void main(String[] args) throws Exception {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DataSource.class, () -> database);
            context.register(LessonBeans.class);
            context.refresh();

            JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
            jdbc.execute("CREATE TABLE lesson_drafts (id INT PRIMARY KEY)");
            jdbc.execute("CREATE TABLE lesson_notes (id INT PRIMARY KEY)");
            DraftWriter writer = context.getBean(DraftWriter.class);
            try {
                workers(1, worker -> writer.saveAndDiscard(worker));
                throw new IllegalStateException("应当抛出 DiscardDraft");
            } catch (DiscardDraft expected) {
                List<Integer> drafts = jdbc.queryForList(READ_DRAFTS, Integer.class);
                List<Integer> notes = jdbc.queryForList(READ_NOTES, Integer.class);
                check("回滚撤销调用线程的草稿，工作线程自动提交的记录仍在",
                        drafts.isEmpty() && notes.equals(List.of(1)), List.of(drafts, notes));
            }
        } finally {
            database.shutdown();
        }
    }
}
