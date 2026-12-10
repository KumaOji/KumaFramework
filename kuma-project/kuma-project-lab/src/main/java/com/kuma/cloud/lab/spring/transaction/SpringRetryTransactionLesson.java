package com.kuma.cloud.lab.spring.transaction;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 将重试和事务放在两个 Bean 上，观察失败回滚与重新开启事务。 */
public final class SpringRetryTransactionLesson {
    private SpringRetryTransactionLesson() {}

    @EnableResilientMethods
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
        Writer writer(JdbcTemplate jdbc) {
            return new Writer(jdbc);
        }

        @Bean
        Catalog catalog(Writer writer) {
            return new Catalog(writer);
        }
    }

    public static class Catalog {
        private final Writer writer;

        Catalog(Writer writer) {
            this.writer = writer;
        }

        @Retryable(includes = TemporaryFailure.class, maxRetries = 1, delay = 0)
        public void publish() {
            // 重试 Bean 调用另一个事务 Bean。每次经过事务代理，获得新的事务边界。
            writer.insert();
        }
    }

    public static class Writer {
        private final JdbcTemplate jdbc;
        private final List<Integer> rowsAtStart = new ArrayList<>();

        Writer(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        @Transactional
        public void insert() {
            boolean active = TransactionSynchronizationManager.isActualTransactionActive();
            check("插入前处于 Spring 事务中", active, active);
            rowsAtStart.add(jdbc.queryForObject("SELECT COUNT(*) FROM retry_books", Integer.class));
            jdbc.update("INSERT INTO retry_books VALUES (?, ?)", 1, "Spring");
            if (rowsAtStart.size() == 1) {
                // 写入后抛出未捕获的运行时异常，事务代理应先回滚，外部重试才开始下一次调用。
                throw new TemporaryFailure();
            }
        }

        public List<Integer> rowsAtStart() {
            return List.copyOf(rowsAtStart);
        }
    }

    private static final class TemporaryFailure extends RuntimeException {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean(DataSource.class, () -> database);
            context.register(LessonBeans.class);
            context.refresh();
            JdbcTemplate jdbc = context.getBean(JdbcTemplate.class);
            jdbc.execute("CREATE TABLE retry_books (id INT PRIMARY KEY, title VARCHAR(80))");

            context.getBean(Catalog.class).publish();
            List<Integer> rowsAtStart = context.getBean(Writer.class).rowsAtStart();
            List<String> saved = jdbc.queryForList("SELECT title FROM retry_books ORDER BY id", String.class);
            check("第一次写入回滚，第二次从空表开始并只提交一行",
                    rowsAtStart.equals(List.of(0, 0)) && saved.equals(List.of("Spring")), List.of(rowsAtStart, saved));
        } finally {
            database.shutdown();
        }
    }
}
