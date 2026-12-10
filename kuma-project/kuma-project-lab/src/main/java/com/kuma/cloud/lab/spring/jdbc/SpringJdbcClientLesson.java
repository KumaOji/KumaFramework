package com.kuma.cloud.lab.spring.jdbc;

import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;
import org.springframework.jdbc.support.GeneratedKeyHolder;

import java.util.Optional;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 JdbcClient 的命名参数、生成键和结果基数操作读写临时 H2 表。 */
public final class SpringJdbcClientLesson {
    private static final String INSERT = "INSERT INTO lessons(title, edition) VALUES (:title, :edition)";
    private static final String SELECT = "SELECT id, title, edition FROM lessons";

    private SpringJdbcClientLesson() {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var template = new JdbcTemplate(database);
            template.execute("""
                    CREATE TABLE lessons (
                        id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                        title VARCHAR(80) NOT NULL,
                        edition INT NOT NULL
                    )
                    """);
            var client = JdbcClient.create(template);
            var keys = new GeneratedKeyHolder();
            int inserted = client.sql(INSERT).param("title", "Java").param("edition", 25).update(keys, "ID");
            Number id = keys.getKey();
            check("使用命名参数插入一条记录，并取得数据库生成的 ID",
                    inserted == 1 && id != null && id.longValue() > 0, id);

            var existing = client.sql(SELECT + " WHERE id = :id")
                    .param("id", id).query(Lesson.class).optional();
            var missing = client.sql(SELECT + " WHERE id = :id")
                    .param("id", -1L).query(Lesson.class).optional();
            check("optional 将一行映射为 record，零行返回空 Optional",
                    existing.equals(Optional.of(new Lesson(id.longValue(), "Java", 25))) && missing.isEmpty(), existing);

            client.sql(INSERT).param("title", "Spring").param("edition", 25).update();
            int actualRows = -1;
            try {
                client.sql(SELECT + " WHERE edition = :edition").param("edition", 25).query(Lesson.class).optional();
            } catch (IncorrectResultSizeDataAccessException expected) {
                actualRows = expected.getActualSize();
            }
            check("optional 遇到多行会报告结果基数错误", actualRows == 2, actualRows);
        } finally {
            database.shutdown();
        }
    }

    public record Lesson(long id, String title, int edition) {}
}
