package com.kuma.cloud.lab.spring.jdbc;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.dao.IncorrectResultSizeDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 JdbcTemplate 单行查询、RowMapper 与命名参数列表查询。 */
public final class SpringJdbcQueryLesson {
    private static final String COLUMNS = "SELECT id, title, price FROM lesson_books";

    private record Book(int id, String title, BigDecimal price) {}

    private static final RowMapper<Book> BOOK_ROW = (row, rowNumber) ->
            new Book(row.getInt("id"), row.getString("title"), row.getBigDecimal("price"));

    private SpringJdbcQueryLesson() {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE lesson_books (id INT PRIMARY KEY, title VARCHAR(80), price DECIMAL(8,2))");
            String title = "Java Reader's Guide";
            jdbc.update("INSERT INTO lesson_books VALUES (?, ?, ?)", 1, title, new BigDecimal("19.90"));
            jdbc.update("INSERT INTO lesson_books VALUES (?, ?, ?)", 2, "Spring Lab", new BigDecimal("29.00"));

            // 标题里的单引号仍是普通文本，用占位符绑定。RowMapper 每取一行就创建一个 Book。
            Book book = jdbc.queryForObject(COLUMNS + " WHERE title = ?", BOOK_ROW, title);
            check("单行查询映射书名和精确的十进制价格",
                    new Book(1, title, new BigDecimal("19.90")).equals(book), book);

            // queryForObject 要求恰好一行。按不存在的 id 查不会得到 null，而会抛空结果异常。
            try {
                jdbc.queryForObject(COLUMNS + " WHERE id = ?", BOOK_ROW, 99);
                throw new IllegalStateException("不存在的书目应该报告空结果");
            } catch (EmptyResultDataAccessException expected) {
                check("单行查询遇到 0 行时抛异常", expected.getActualSize() == 0, expected.getActualSize());
            }
            try {
                jdbc.queryForObject(COLUMNS, BOOK_ROW);
                throw new IllegalStateException("单行接口应该拒绝多行结果");
            } catch (IncorrectResultSizeDataAccessException expected) {
                check("单行查询遇到 2 行时抛异常", expected.getActualSize() == 2, expected.getActualSize());
            }

            // NamedParameterJdbcTemplate 把 List 展开为 IN 子句的多个占位符，不用拼接输入。
            // 若调用方没有选任何 id，应提前返回空集合，避免将空列表传到 IN 中。
            var named = new NamedParameterJdbcTemplate(jdbc);
            List<Book> selected = named.query(
                    COLUMNS + " WHERE id IN (:ids) ORDER BY id", Map.of("ids", List.of(2, 1, 99)), BOOK_ROW);
            List<Integer> ids = selected.stream().map(Book::id).toList();
            check("批量查询忽略未命中的 id，按 ORDER BY 返回 1、2", ids.equals(List.of(1, 2)), ids);

            // JdbcTemplate 翻译驱动异常。这里的主键冲突可以按 Spring 的异常类型捕获，同时保留原始原因。
            try {
                jdbc.update("INSERT INTO lesson_books VALUES (?, ?, ?)", 1, "重复编号", BigDecimal.ONE);
                throw new IllegalStateException("主键重复应该失败");
            } catch (DuplicateKeyException expected) {
                Throwable cause = expected.getMostSpecificCause();
                check("数据库约束异常被翻译成 DuplicateKeyException，原记录保持不变",
                        cause instanceof SQLException sql && "23505".equals(sql.getSQLState())
                                && book.equals(jdbc.queryForObject(COLUMNS + " WHERE id = 1", BOOK_ROW)),
                        cause.getClass().getSimpleName());
            }
        } finally {
            database.shutdown();
        }
    }
}
