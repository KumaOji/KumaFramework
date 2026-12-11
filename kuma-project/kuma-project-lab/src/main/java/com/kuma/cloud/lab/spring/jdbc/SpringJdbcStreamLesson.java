package com.kuma.cloud.lab.spring.jdbc;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.HikariPoolMXBean;
import org.springframework.jdbc.InvalidResultSetAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察查询流何时关闭，以及事务持有的连接何时归还。 */
public final class SpringJdbcStreamLesson {
    private static final String QUERY = "SELECT title FROM lesson_stream ORDER BY id";
    private static final String COUNT = "SELECT COUNT(*) FROM lesson_stream";

    private SpringJdbcStreamLesson() {}

    public static void main(String[] args) {
        var config = new HikariConfig();
        config.setJdbcUrl("jdbc:h2:mem:lesson_stream_" + UUID.randomUUID());
        config.setUsername("sa");
        config.setMaximumPoolSize(1);
        config.setConnectionTimeout(1_000);
        try (var pool = new HikariDataSource(config)) {
            var jdbc = new JdbcTemplate(pool);
            jdbc.execute("CREATE TABLE lesson_stream (id INT PRIMARY KEY, title VARCHAR(40))");
            jdbc.update("INSERT INTO lesson_stream VALUES (1, 'Java'), (2, 'Spring'), (3, 'JDBC')");
            var metrics = pool.getHikariPoolMXBean();

            List<Integer> mappedRows = new ArrayList<>();
            try (var rows = jdbc.queryForStream(QUERY, (result, rowNumber) -> {
                mappedRows.add(rowNumber);
                return result.getString("title");
            })) {
                int borrowed = metrics.getActiveConnections();
                check("打开查询流时已借到连接，RowMapper 尚未运行",
                        borrowed == 1 && mappedRows.isEmpty(), List.of(borrowed, mappedRows));
                String first = rows.findFirst().orElseThrow();
                int afterRead = metrics.getActiveConnections();
                check("findFirst 只映射首行，连接仍由流占用",
                        first.equals("Java") && mappedRows.equals(List.of(0)) && afterRead == 1,
                        List.of(first, mappedRows, afterRead));
            }
            int afterClose = metrics.getActiveConnections();
            check("事务外关闭查询流后，连接归还给池", afterClose == 0, afterClose);

            var transactions = new TransactionTemplate(new DataSourceTransactionManager(pool));
            transactions.executeWithoutResult(status -> {
                try (var rows = jdbc.queryForStream(QUERY, (result, rowNumber) -> result.getString("title"))) {
                    var titles = rows.toList();
                    check("事务内可读完查询流", titles.equals(List.of("Java", "Spring", "JDBC")), titles);
                }
                int active = metrics.getActiveConnections();
                Integer count = jdbc.queryForObject(COUNT, Integer.class);
                check("事务内关闭流后，下一条 SQL 复用仍与事务绑定的唯一连接",
                        active == 1 && Integer.valueOf(3).equals(count), List.of(active, count));
            });
            int afterCommit = metrics.getActiveConnections();
            check("事务结束后才归还事务连接", afterCommit == 0, afterCommit);

            checkMapperFailure(jdbc, transactions, metrics);
        }
    }

    private static void checkMapperFailure(JdbcTemplate jdbc, TransactionTemplate transactions, HikariPoolMXBean metrics) {
        List<String> visited = new ArrayList<>();
        var mappingFailure = new SQLException("模拟第二行映射失败");
        try {
            transactions.executeWithoutResult(status -> {
                jdbc.update("UPDATE lesson_stream SET title = ? WHERE id = 1", "未提交的修改");
                try (var rows = jdbc.queryForStream(QUERY, (result, rowNumber) -> {
                    String title = result.getString("title");
                    visited.add(title);
                    if (rowNumber == 1) {
                        throw mappingFailure;
                    }
                    return title;
                })) {
                    rows.toList();
                    throw new AssertionError("遍历到第二行时应抛出映射异常");
                } catch (InvalidResultSetAccessException failure) {
                    int active = metrics.getActiveConnections();
                    check("第二行映射失败后流已退出，连接仍归事务持有",
                            failure.getSQLException() == mappingFailure && active == 1
                                    && visited.equals(List.of("未提交的修改", "Spring")),
                            List.of(visited, active));
                    throw failure;
                }
            });
            throw new AssertionError("映射失败应离开事务边界");
        } catch (InvalidResultSetAccessException expected) {
            int afterRollback = metrics.getActiveConnections();
            var titles = jdbc.queryForList(QUERY, String.class);
            check("映射异常触发回滚，连接归还且下一次查询读到原值",
                    afterRollback == 0 && titles.equals(List.of("Java", "Spring", "JDBC")),
                    List.of(afterRollback, titles));
        }
    }
}
