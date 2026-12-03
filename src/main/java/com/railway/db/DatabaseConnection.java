package com.railway.db;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {

    public static final String ENV_DB_URL = "DB_URL";
    public static final String ENV_DB_USER = "DB_USER";
    public static final String ENV_DB_PASSWORD = "DB_PASSWORD";

    private static final int VALIDATION_TIMEOUT_SECONDS = 5;

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        String url = requireNonBlankEnv(ENV_DB_URL);
        String user = requireNonBlankEnv(ENV_DB_USER);
        String password = requireEnv(ENV_DB_PASSWORD);

        return DriverManager.getConnection(url, user, password);
    }

    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection.isValid(VALIDATION_TIMEOUT_SECONDS);
        } catch (IllegalStateException | SQLException e) {
            System.err.println("Database connection failed: " + e.getMessage());
            return false;
        }
    }

    public static void main(String[] args) {
        if (testConnection()) {
            System.out.println("Successfully connected to MySQL database.");
        } else {
            System.exit(1);
        }
    }

    private static String requireNonBlankEnv(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required environment variable: " + name);
        }
        return value;
    }

    private static String requireEnv(String name) {
        String value = System.getenv(name);
        if (value == null) {
            throw new IllegalStateException(
                    "Missing required environment variable: " + name);
        }
        return value;
    }
}
