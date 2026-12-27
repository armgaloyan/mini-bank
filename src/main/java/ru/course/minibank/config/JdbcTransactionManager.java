package ru.course.minibank.config;

import java.sql.SQLException;

public class JdbcTransactionManager implements CustomTransactionManager {
    @Override
    public void execute(Runnable action) {
        try (var connection = JdbcConnectionFactory.getCurrentConnection()) {
            connection.setAutoCommit(false);
            try {
                action.run();
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        } finally {
            JdbcConnectionFactory.removeCurrentConnection();
        }
    }
}
