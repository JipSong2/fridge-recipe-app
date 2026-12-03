package com.fridge.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Creates JDBC connections with DriverManager (no connection pool).
 * Always close connections with try-with-resources.
 */
public final class DBConnection {

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(
                    "MySQL JDBC driver not found. Check the mysql-connector-j dependency in pom.xml.", e);
        }
        String host = ConfigLoader.get("db.host", "localhost");
        String port = ConfigLoader.get("db.port", "3306");
        String name = ConfigLoader.get("db.name", "fridge_db");
        URL = "jdbc:mysql://" + host + ":" + port + "/" + name
                + "?allowPublicKeyRetrieval=true&serverTimezone=Asia/Seoul&characterEncoding=UTF-8";
        USER = ConfigLoader.get("db.user");
        PASSWORD = ConfigLoader.get("db.password");
    }

    private DBConnection() {
    }

    /** Opens a new connection. The caller must close it. */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    /** Closes resources quietly (null-safe). Mainly for code that cannot use try-with-resources. */
    public static void close(AutoCloseable... resources) {
        for (AutoCloseable resource : resources) {
            if (resource != null) {
                try {
                    resource.close();
                } catch (Exception ignored) {
                    // nothing to do
                }
            }
        }
    }

    /** Rolls back a transaction quietly (null-safe). */
    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException ignored) {
                // nothing to do
            }
        }
    }
}
