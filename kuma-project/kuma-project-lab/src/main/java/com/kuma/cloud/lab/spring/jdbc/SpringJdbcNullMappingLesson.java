package com.kuma.cloud.lab.spring.jdbc;

import org.springframework.beans.TypeMismatchException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 JDBC 原始类型读取、可空映射与 SQL 聚合的缺失值语义。 */
public final class SpringJdbcNullMappingLesson {
    private static final String AGGREGATE = """
            SELECT COUNT(*) AS total_rows, COUNT(points) AS recorded_rows, SUM(points) AS total_points
            FROM lesson_scores
            """;

    private record Score(int id, int primitive, boolean nullAfterPoints, boolean nullAfterId, Integer nullable) {}

    private record Totals(long rows, long recorded, Long points) {}

    public record NullableScore(Integer points) {}

    public static final class PrimitiveScore {
        private int points = -1;

        public int getPoints() {
            return points;
        }

        public void setPoints(int points) {
            this.points = points;
        }
    }

    private static final RowMapper<Totals> TOTAL_ROW = (row, rowIndex) -> new Totals(
            row.getLong("total_rows"), row.getLong("recorded_rows"), row.getObject("total_points", Long.class));

    private SpringJdbcNullMappingLesson() {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE lesson_scores (id INT PRIMARY KEY, points INT)");
            jdbc.update("INSERT INTO lesson_scores VALUES (1, NULL), (2, 0), (3, 8), (4, 4)");

            var scores = jdbc.query("SELECT id, points FROM lesson_scores ORDER BY id", (row, index) -> {
                int points = row.getInt("points");
                boolean nullAfterPoints = row.wasNull();
                int id = row.getInt("id");
                // wasNull 只描述最近一次读取。读了非空 id 后再调用，无法判断 points 是否缺失。
                boolean nullAfterId = row.wasNull();
                return new Score(id, points, nullAfterPoints, nullAfterId, row.getObject("points", Integer.class));
            });
            check("getInt 对 NULL 和零都返回 0，立即检查 wasNull 或用 Integer 映射才能区分",
                    scores.equals(List.of(new Score(1, 0, true, false, null), new Score(2, 0, false, false, 0),
                            new Score(3, 8, false, false, 8), new Score(4, 4, false, false, 4))),
                    scores);

            checkAutomaticMappers(jdbc);

            Totals overall = jdbc.queryForObject(AGGREGATE, TOTAL_ROW);
            check("COUNT(*) 包含缺失分数所在行，COUNT(points) 只数已记录的分数",
                    new Totals(4, 3, 12L).equals(overall), overall);

            Totals missing = jdbc.queryForObject(AGGREGATE + "WHERE id = ?", TOTAL_ROW, 1);
            Totals empty = jdbc.queryForObject(AGGREGATE + "WHERE id = ?", TOTAL_ROW, 99);
            check("仅有 NULL 和没有匹配行时 SUM 都是 NULL，行数仍可区分这两种情况",
                    new Totals(1, 0, null).equals(missing) && new Totals(0, 0, null).equals(empty),
                    List.of(missing, empty));
        } finally {
            database.shutdown();
        }
    }

    private static void checkAutomaticMappers(JdbcTemplate jdbc) {
        String query = "SELECT points FROM lesson_scores ORDER BY id";
        var nullable = jdbc.query(query, new DataClassRowMapper<>(NullableScore.class));
        check("构造器参数使用 Integer 时，自动映射保留 NULL 与零的区别",
                nullable.equals(List.of(new NullableScore(null), new NullableScore(0), new NullableScore(8),
                        new NullableScore(4))), nullable);

        var mapper = new BeanPropertyRowMapper<>(PrimitiveScore.class);
        try {
            jdbc.query(query, mapper);
            throw new AssertionError("默认映射不应接受 int 属性的 NULL 输入");
        } catch (TypeMismatchException failure) {
            check("默认的 BeanPropertyRowMapper 无法把 NULL 赋给 int 属性",
                    "points".equals(failure.getPropertyName()) && failure.getValue() == null
                            && failure.getRequiredType() == int.class, failure.getMessage());
        }

        mapper.setPrimitivesDefaultedForNullValue(true);
        var points = jdbc.query(query, mapper).stream().map(PrimitiveScore::getPoints).toList();
        check("忽略基本类型的 NULL 输入后，保留 Bean 初始化的 -1，实际零值照常赋值",
                points.equals(List.of(-1, 0, 8, 4)), points);
    }
}
