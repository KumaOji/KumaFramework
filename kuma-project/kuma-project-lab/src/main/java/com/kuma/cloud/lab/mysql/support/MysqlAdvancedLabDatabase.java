package com.kuma.cloud.lab.mysql.support;

import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

/** Creates and cleans up the temporary InnoDB table shared by the MySQL and Redis labs. */
public final class MysqlAdvancedLabDatabase implements AutoCloseable {
    private final DataSource source;
    private final String table = "kuma_p0_lab.p0_" + UUID.randomUUID().toString().replace("-", "");

    public MysqlAdvancedLabDatabase(DataSource source) throws SQLException {
        this.source = source;
        try (var connection = source.getConnection()) {
            if (!connection.getMetaData().getDatabaseProductName().equalsIgnoreCase("MySQL")) {
                throw new IllegalArgumentException("This lesson requires MySQL/InnoDB");
            }
            execute(connection, "CREATE DATABASE IF NOT EXISTS kuma_p0_lab");
            execute(connection, "CREATE TABLE " + table
                    + " (id INT PRIMARY KEY, dept INT NOT NULL, score INT NOT NULL,"
                    + " payload VARCHAR(80), KEY ix_dept_score(dept,score)) ENGINE=InnoDB");
            try (var insert = connection.prepareStatement("INSERT INTO " + table + " VALUES (?,?,?,?)")) {
                insert.setQueryTimeout(5);
                for (int i = 1; i <= 200; i++) {
                    insert.setInt(1, i * 10);
                    insert.setInt(2, i % 10);
                    insert.setInt(3, i);
                    insert.setString(4, "value-" + i);
                    insert.addBatch();
                }
                insert.executeBatch();
            } catch (SQLException | RuntimeException failure) {
                try {
                    execute(connection, "DROP TABLE IF EXISTS " + table);
                } catch (SQLException cleanup) {
                    failure.addSuppressed(cleanup);
                }
                throw failure;
            }
        }
    }

    public DataSource source() {
        return source;
    }

    public String table() {
        return table;
    }

    @Override
    public void close() throws SQLException {
        try (var connection = source.getConnection()) {
            execute(connection, "DROP TABLE IF EXISTS " + table);
        }
    }

    public static DataSource fromEnvironment() {
        String url = System.getenv("KUMA_LAB_P0_JDBC_URL");
        if (url == null || !url.startsWith("jdbc:mysql:")) {
            throw new IllegalArgumentException("Set KUMA_LAB_P0_JDBC_URL (jdbc:mysql:)");
        }
        var source = new DriverManagerDataSource(url, required("KUMA_LAB_P0_JDBC_USER"), required("KUMA_LAB_P0_JDBC_PASSWORD"));
        var props = new Properties();
        props.setProperty("connectTimeout", "5000");
        props.setProperty("socketTimeout", "10000");
        source.setConnectionProperties(props);
        return source;
    }

    private static String required(String key) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Set " + key);
        }
        return value;
    }

    public static void execute(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.setQueryTimeout(5);
            statement.execute(sql);
        }
    }

    public static int number(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.setQueryTimeout(5);
            try (var rows = statement.executeQuery(sql)) {
                if (!rows.next()) {
                    throw new SQLException("No row");
                }
                return rows.getInt(1);
            }
        }
    }

    public static List<Map<String, Object>> query(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.setQueryTimeout(5);
            try (var rows = statement.executeQuery(sql)) {
                var result = new ArrayList<Map<String, Object>>();
                var metadata = rows.getMetaData();
                while (rows.next()) {
                    var row = new LinkedHashMap<String, Object>();
                    for (int i = 1; i <= metadata.getColumnCount(); i++) {
                        row.put(metadata.getColumnLabel(i), rows.getObject(i));
                    }
                    result.add(row);
                }
                return result;
            }
        }
    }

    public static int update(Connection connection, String sql) throws SQLException {
        try (var statement = connection.createStatement()) {
            statement.setQueryTimeout(5);
            return statement.executeUpdate(sql);
        }
    }
}
