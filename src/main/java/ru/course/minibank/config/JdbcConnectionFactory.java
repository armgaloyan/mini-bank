package ru.course.minibank.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class JdbcConnectionFactory {

    private static final String URL = "jdbc:postgresql://localhost:5432/mini_bank";
    private static final String USERNAME = "postgres";
    private static final String PASSWORD  = "";
    private static final ThreadLocal<Connection> CURRENT_CONNECTION  = new ThreadLocal<>();


    private JdbcConnectionFactory() {}

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(URL, USERNAME, PASSWORD);
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось получить соединение с БД", e);
        }
    }
    public static Connection getCurrentConnection() {
        if (CURRENT_CONNECTION.get() == null) {
            try {
                CURRENT_CONNECTION.set(DriverManager.getConnection(URL, USERNAME, PASSWORD));
            } catch (SQLException e) {
                throw new RuntimeException("Не удалось получить соединение с БД", e);
            }
        }
        return CURRENT_CONNECTION.get();
    }

    public static void removeCurrentConnection() {
        CURRENT_CONNECTION.remove();
    }

}
