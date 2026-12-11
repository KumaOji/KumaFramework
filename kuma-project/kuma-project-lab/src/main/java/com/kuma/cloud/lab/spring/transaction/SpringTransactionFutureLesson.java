package com.kuma.cloud.lab.spring.transaction;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较 Future 在事务方法返回时已经失败和返回后才失败的写入结果。 */
public final class SpringTransactionFutureLesson {
    private SpringTransactionFutureLesson() {}

    @EnableTransactionManagement
    static class LessonBeans {
        @Bean
        DataSourceTransactionManager transactionManager(DataSource source) {
            return new DataSourceTransactionManager(source);
        }

        @Bean
        DraftWriter draftWriter(DataSource source) {
            return new DraftWriter(new JdbcTemplate(source));
        }
    }

    public static class DraftWriter {
        private final JdbcTemplate jdbc;

        DraftWriter(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        @Transactional
        public CompletableFuture<Void> save(int id, CompletableFuture<Void> publication) {
            boolean active = TransactionSynchronizationManager.isActualTransactionActive();
            check("写入草稿时事务已开启", active, id);
            jdbc.update("INSERT INTO drafts VALUES (?)", id);
            return publication;
        }
    }

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DataSource.class, () -> database);
            context.register(LessonBeans.class);
            context.refresh();
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE drafts (id INT PRIMARY KEY)");
            var writer = context.getBean(DraftWriter.class);
            var failure = new IllegalStateException("发布失败");

            var alreadyFailed = writer.save(1, CompletableFuture.failedFuture(failure));
            expectFailure(alreadyFailed, failure);
            var rolledBack = savedDrafts(jdbc);
            check("方法返回时 Future 已异常完成，草稿写入回滚", rolledBack.isEmpty(), rolledBack);

            var pending = new CompletableFuture<Void>();
            var returned = writer.save(2, pending);
            var committed = savedDrafts(jdbc);
            check("方法返回时 Future 仍未完成，草稿已经提交",
                    !returned.isDone() && committed.equals(List.of(2)), committed);

            check("在事务方法返回后将 Future 标为失败", pending.completeExceptionally(failure), pending.isDone());
            expectFailure(returned, failure);
            var afterFailure = savedDrafts(jdbc);
            check("调用方读到延迟失败，已经提交的草稿仍在", afterFailure.equals(committed), afterFailure);
        } finally {
            database.shutdown();
        }
    }

    private static List<Integer> savedDrafts(JdbcTemplate jdbc) {
        return jdbc.queryForList("SELECT id FROM drafts ORDER BY id", Integer.class);
    }

    private static void expectFailure(CompletableFuture<Void> publication, RuntimeException failure) {
        check("发布结果已经完成，可以读取结果", publication.isDone(), publication.isDone());
        try {
            publication.join();
            throw new AssertionError("发布结果应携带失败原因");
        } catch (CompletionException expected) {
            check("join 暴露原始发布异常", expected.getCause() == failure, expected.getCause());
        }
    }
}
