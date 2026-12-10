package com.kuma.cloud.lab.spring.jdbc;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Arrays;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 向 H2 批量插入，验证约束失败前已写入的行也会随事务回滚。 */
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
                        jdbc.batchUpdate(INSERT, List.of(new Object[]{3, "JDBC"}, new Object[]{2, "重复编号"}));
                    } catch (DuplicateKeyException failure) {
                        var inside = ids(jdbc);
                        check("H2 在批次报错前已执行首条插入，事务内暂时能看到它",
                                inside.equals(List.of(1, 2, 3)), inside);
                        throw failure;
                    }
                });
            } catch (DuplicateKeyException expected) {
                duplicate = true;
            }
            var afterRollback = ids(jdbc);
            check("重复主键异常离开事务后，首条插入也已回滚",
                    duplicate && afterRollback.equals(List.of(1, 2)), afterRollback);

            transaction.executeWithoutResult(status -> jdbc.batchUpdate(INSERT,
                    List.of(new Object[]{3, "JDBC"}, new Object[]{4, "事务"})));
            var committed = ids(jdbc);
            check("纠正主键后可重新执行同一批次", committed.equals(List.of(1, 2, 3, 4)), committed);
        } finally {
            database.shutdown();
        }
    }

    private static List<Integer> ids(JdbcTemplate jdbc) {
        return jdbc.queryForList("SELECT id FROM lessons ORDER BY id", Integer.class);
    }
}
