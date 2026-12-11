package com.kuma.cloud.lab.spring.jdbc;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.BatchUpdateException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较 H2 批处理约束失败后，事务回滚和自动提交留下的数据。 */
public final class SpringJdbcBatchLesson {
    private static final String INSERT = "INSERT INTO lessons(id, title) VALUES (?, ?)";

    private SpringJdbcBatchLesson() {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE lessons (id INT PRIMARY KEY, title VARCHAR(80) NOT NULL)");
            var transaction = new TransactionTemplate(new DataSourceTransactionManager(database));
            var inserted = jdbc.batchUpdate(INSERT, List.of(new Object[]{1, "Java"}, new Object[]{2, "Spring"}));
            check("成功批次为两个参数组分别返回更新计数",
                    Arrays.equals(inserted, new int[]{1, 1}) && ids(jdbc).equals(List.of(1, 2)),
                    Arrays.toString(inserted));

            boolean duplicate = false;
            try {
                transaction.executeWithoutResult(status -> {
                    try {
                        jdbc.batchUpdate(INSERT, batchWithDuplicate(3, 4));
                    } catch (DuplicateKeyException failure) {
                        checkUpdateCounts(failure);
                        var inside = ids(jdbc);
                        check("H2 继续执行失败语句之后的插入，事务内可看到两条新记录",
                                inside.equals(List.of(1, 2, 3, 4)), inside);
                        throw failure;
                    }
                });
            } catch (DuplicateKeyException expected) {
                duplicate = true;
            }
            var afterRollback = ids(jdbc);
            check("重复主键异常离开事务后，两条成功执行的插入都已回滚",
                    duplicate && afterRollback.equals(List.of(1, 2)), afterRollback);

            transaction.executeWithoutResult(status -> jdbc.batchUpdate(INSERT,
                    List.of(new Object[]{3, "JDBC"}, new Object[]{5, "修正编号"}, new Object[]{4, "事务"})));
            var committed = ids(jdbc);
            check("纠正主键后可重试整个批次", committed.equals(List.of(1, 2, 3, 4, 5)), committed);

            try {
                jdbc.batchUpdate(INSERT, batchWithDuplicate(6, 7));
                throw new AssertionError("自动提交模式下重复主键也应使批次报错");
            } catch (DuplicateKeyException failure) {
                checkUpdateCounts(failure);
                var afterFailure = ids(jdbc);
                check("自动提交下，失败语句前后的两条插入都已保留",
                        afterFailure.equals(List.of(1, 2, 3, 4, 5, 6, 7)), afterFailure);
            }
        } finally {
            database.shutdown();
        }
    }

    private static List<Object[]> batchWithDuplicate(int firstId, int lastId) {
        return List.of(new Object[]{firstId, "JDBC"}, new Object[]{2, "重复编号"}, new Object[]{lastId, "事务"});
    }

    private static void checkUpdateCounts(DuplicateKeyException failure) {
        if (!(failure.getCause() instanceof BatchUpdateException batchFailure)) {
            throw new AssertionError("预期 Spring 保留 JDBC 批处理异常", failure);
        }
        int[] counts = batchFailure.getUpdateCounts();
        check("H2 的更新计数保留每条语句的执行结果",
                Arrays.equals(counts, new int[]{1, Statement.EXECUTE_FAILED, 1}), Arrays.toString(counts));
    }

    private static List<Integer> ids(JdbcTemplate jdbc) {
        return jdbc.queryForList("SELECT id FROM lessons ORDER BY id", Integer.class);
    }
}
