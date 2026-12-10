package com.kuma.cloud.lab.spring.jdbc;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照逐行映射和使用 ResultSetExtractor 组装一对多对象。 */
public final class SpringJdbcAggregateLesson {
    private static final String JOINED = """
            SELECT o.id AS order_id, o.label AS order_label, l.id AS line_id, l.title AS line_title
            FROM lesson_orders o LEFT JOIN lesson_lines l ON l.order_id = o.id
            ORDER BY o.id, l.id
            """;

    private SpringJdbcAggregateLesson() {}

    private record Order(int id, String label, List<String> titles) {}
    private record PendingOrder(String label, List<String> titles) {}

    public static void main(String[] args) {
        var database = new EmbeddedDatabaseBuilder().generateUniqueName(true).setType(EmbeddedDatabaseType.H2).build();
        try {
            var jdbc = new JdbcTemplate(database);
            jdbc.execute("CREATE TABLE lesson_orders (id INT PRIMARY KEY, label VARCHAR(80))");
            jdbc.execute("CREATE TABLE lesson_lines (id INT PRIMARY KEY, order_id INT, title VARCHAR(80))");
            jdbc.update("INSERT INTO lesson_orders VALUES (?, ?), (?, ?)", 1, "已选课程", 2, "空目录");
            jdbc.update("INSERT INTO lesson_lines VALUES (?, ?, ?), (?, ?, ?)", 1, 1, "Java", 2, 1, "Spring");

            // RowMapper 一行产生一个结果，主表 id 在明细行上会重复出现。
            List<Integer> rowOrderIds = jdbc.query(JOINED, (row, index) -> row.getInt("order_id"));
            check("两条明细导致父订单出现在两行，空订单仍有一行",
                    rowOrderIds.equals(List.of(1, 1, 2)), rowOrderIds);

            // 整个 ResultSet 交给提取器可以跨行收集，再按订单组装不可修改的结果。
            ResultSetExtractor<List<Order>> extractor = SpringJdbcAggregateLesson::extractOrders;
            List<Order> orders = jdbc.query(JOINED, extractor);
            check("组装出两个独立订单，LEFT JOIN 的 NULL 没有形成假明细",
                    List.of(new Order(1, "已选课程", List.of("Java", "Spring")),
                            new Order(2, "空目录", List.of())).equals(orders), orders);
        } finally {
            database.shutdown();
        }
    }

    private static List<Order> extractOrders(ResultSet rows) throws SQLException {
        var grouped = new LinkedHashMap<Integer, PendingOrder>();
        while (rows.next()) {
            int id = rows.getInt("order_id");
            String label = rows.getString("order_label");
            PendingOrder order = grouped.computeIfAbsent(id, key -> new PendingOrder(label, new ArrayList<>()));
            // getObject 保留 SQL NULL。直接 getInt 返回 0，需要额外调用 wasNull 才能区分。
            if (rows.getObject("line_id", Integer.class) != null) {
                order.titles().add(rows.getString("line_title"));
            }
        }
        return grouped.entrySet().stream()
                .map(entry -> new Order(entry.getKey(), entry.getValue().label(), List.copyOf(entry.getValue().titles())))
                .toList();
    }
}
