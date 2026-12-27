package ru.course.minibank.dao.jdbc;

import ru.course.minibank.config.JdbcConnectionFactory;
import ru.course.minibank.domain.Account;
import ru.course.minibank.domain.AccountStatus;
import ru.course.minibank.domain.Client;
import ru.course.minibank.dto.ClientBalanceDto;
import ru.course.minibank.exception.AccountNotFoundException;
import ru.course.minibank.repository.AccountRepository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcAccountRepository implements AccountRepository {

    private final static String SELECT_ACCOUNT_WITH_CLIENT_SQL =
            """
            SELECT a.id, a.account_number, a.currency, a.balance, a.status, a.opened_at, a.closed_at,
                       c.id AS client_id, c.full_name, c.phone, c.created_at
            FROM accounts a
            JOIN clients c ON a.client_id = c.id
            """;

    @Override
    public Optional<Account> findById(Long id) {
        final String findByIdSql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE a.id = ?
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(findByIdSql)) {
            connection.setAutoCommit(false);

            preparedStatement.setLong(1, id);
            var resultSet = preparedStatement.executeQuery();

            if (!resultSet.next()) {
                connection.rollback();
                return Optional.empty();
            }
            var result = mapAccount(resultSet);
            connection.commit();
            return Optional.of(result);
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске счета с id = " + id, e);
        }
    }

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        final String findByAccountNumberSql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE a.account_number = ?
                """;
        var connection = JdbcConnectionFactory.getCurrentConnection();
        try (var preparedStatement = connection.prepareStatement(findByAccountNumberSql)) {

            preparedStatement.setString(1, accountNumber);
            var resultSet = preparedStatement.executeQuery();

            if (!resultSet.next()) {
                return Optional.empty();
            }
            var result = mapAccount(resultSet);
            return Optional.of(result);
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске счета по номеру accountNumber = " + accountNumber, e);
        }
    }

    @Override
    public List<Account> findAllByClientId(Long id) {
        final String findAllByClientIdSql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE c.id = ?
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(findAllByClientIdSql)) {
            connection.setAutoCommit(false);

            preparedStatement.setLong(1, id);
            var resultSet = preparedStatement.executeQuery();

            List<Account> result = new ArrayList<>();
            while (resultSet.next()) {
                result.add(mapAccount(resultSet));
            }
            connection.commit();
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске счетов клиента с id = " + id, e);
        }
    }

    @Override
    public List<Account> findActiveAccounts() {
        final String findActiveAccountsSql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE a.status = 'ACTIVE'
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(findActiveAccountsSql)) {
            connection.setAutoCommit(false);

            var resultSet = preparedStatement.executeQuery();

            List<Account> result = new ArrayList<>();
            while (resultSet.next()) {
                result.add(mapAccount(resultSet));
            }
            connection.commit();
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске счетов со статусом ACTIVE", e);
        }
    }

    @Override
    public List<Account> findAccountsWithBalanceGreaterThan(BigDecimal amount) {
        final String findAccountsWithBalanceGreaterThanSql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE a.balance > ?
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(findAccountsWithBalanceGreaterThanSql)) {
            connection.setAutoCommit(false);
            preparedStatement.setBigDecimal(1, amount);
            var resultSet = preparedStatement.executeQuery();

            List<Account> result = new ArrayList<>();
            while (resultSet.next()) {
                result.add(mapAccount(resultSet));
            }
            connection.commit();
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске счетов с балансом больше, чем " + amount, e);
        }
    }

    @Override
    public List<Account> findAccountsByCurrency(String currency) {
        final String findAccountsByCurrencySql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE a.currency = ?
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(findAccountsByCurrencySql)) {
            connection.setAutoCommit(false);
            preparedStatement.setString(1, currency);
            var resultSet = preparedStatement.executeQuery();

            List<Account> result = new ArrayList<>();
            while (resultSet.next()) {
                result.add(mapAccount(resultSet));
            }
            connection.commit();
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске счетов с валютой = " + currency, e);
        }
    }

    @Override
    public List<Account> findBlockedAccounts() {
        final String findBlockedAccountsSql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE a.status = 'BLOCKED'
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(findBlockedAccountsSql)) {
            connection.setAutoCommit(false);
            var resultSet = preparedStatement.executeQuery();

            List<Account> result = new ArrayList<>();
            while (resultSet.next()) {
                result.add(mapAccount(resultSet));
            }
            connection.commit();
            return result;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске заблокированных счетов", e);
        }
    }

    @Override
    public void updateBalance(Long accountId, BigDecimal newBalance) {
        final String updateBalanceSql = """
                UPDATE accounts
                SET balance = ?
                WHERE id = ?
                """;
        var connection = JdbcConnectionFactory.getCurrentConnection();
        try (var preparedStatement = connection.prepareStatement(updateBalanceSql)) {

            preparedStatement.setBigDecimal(1, newBalance);
            preparedStatement.setLong(2, accountId);

            int result = preparedStatement.executeUpdate();
            if (result != 1) {
                throw new AccountNotFoundException("Счет id = " + accountId + " не найден");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось обновить баланс счета id = " + accountId, e);
        }
    }

    @Override
    public void updateStatus(Long accountId, AccountStatus status) {
        final String updateStatusSql = """
                UPDATE accounts
                SET status = ?,
                    closed_at = CASE
                        WHEN ? = 'CLOSED' AND closed_at IS NULL THEN now()
                        WHEN ? IN ('ACTIVE', 'BLOCKED') THEN null
                        ELSE closed_at
                    END
                WHERE id = ?
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(updateStatusSql)) {
            connection.setAutoCommit(false);

            preparedStatement.setString(1, status.name());
            preparedStatement.setString(2, status.name());
            preparedStatement.setString(3, status.name());
            preparedStatement.setLong(4, accountId);

            int result = preparedStatement.executeUpdate();
            if (result == 1) {
                connection.commit();
            } else {
                connection.rollback();
                throw new AccountNotFoundException("Счет id = " + accountId + " не найден");
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось обновить статус счета id = " + accountId, e);
        }
    }

    @Override
    public List<ClientBalanceDto> findClientBalanceSummary() {
        final String printClientBalanceSummarySql = """
                SELECT c.full_name, count(a.balance) as account_count, COALESCE(sum(a.balance), 0) AS total_balance, COALESCE(avg(a.balance), 0) AS average_balance
                FROM clients c
                LEFT JOIN accounts a ON a.client_id = c.id
                GROUP BY c.id
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var statement = connection.createStatement()) {
            var resultSet = statement.executeQuery(printClientBalanceSummarySql);

            List<ClientBalanceDto> resultList = new ArrayList<>();
            while (resultSet.next()) {
                resultList.add(new ClientBalanceDto(
                        resultSet.getString("full_name"),
                        resultSet.getLong("account_count"),
                        resultSet.getBigDecimal("total_balance"),
                        resultSet.getDouble("average_balance")
                ));
            }
            return resultList;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при вычислении суммы балансов клиентов", e);
        }
    }

    @Override
    public List<Client> findRichClients(BigDecimal minTotalBalance) {
        final String findRichClientsSql = """
                SELECT c.id, c.full_name, c.phone, c.created_at
                FROM clients c
                JOIN accounts a ON c.id = a.client_id
                GROUP BY c.id
                HAVING SUM(a.balance) > ?
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
        var preparedStatement = connection.prepareStatement(findRichClientsSql)) {
            preparedStatement.setBigDecimal(1, minTotalBalance);
            var resultSet = preparedStatement.executeQuery();
            List<Client> resultList = new ArrayList<>();
            while (resultSet.next()) {
                Client client = new Client();
                client.setId(resultSet.getLong("id"));
                client.setFullName(resultSet.getString("full_name"));
                client.setPhone(resultSet.getString("phone"));
                client.setCreatedAt(resultSet.getTimestamp("created_at"));
                resultList.add(client);
            }
            return resultList;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске клиентов с суммарным балансом больше, чем " + minTotalBalance, e);
        }
    }

    @Override
    public List<Account> findAccountsWithTransfers() {
        final String findAccountsWithTransfersSql = SELECT_ACCOUNT_WITH_CLIENT_SQL + """
                WHERE EXISTS(
                    SELECT 1 FROM transfers WHERE from_account_id = a.id
                    UNION ALL
                    SELECT 1 FROM transfers WHERE to_account_id = a.id
                )
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var statement = connection.createStatement()) {
            var resultSet = statement.executeQuery(findAccountsWithTransfersSql);

            List<Account> resultList = new ArrayList<>();
            while (resultSet.next()) {
                resultList.add(mapAccount(resultSet));
            }
            return resultList;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске счетов с переводами", e);
        }
    }

    private Account mapAccount(ResultSet resultSet) throws SQLException {
        var client = new Client();
        client.setId(resultSet.getLong("client_id"));
        client.setFullName(resultSet.getString("full_name"));
        client.setPhone(resultSet.getString("phone"));
        client.setCreatedAt(resultSet.getTimestamp("created_at"));

        return new Account(
                resultSet.getLong("id"),
                client,
                resultSet.getString("account_number"),
                Account.Currency.valueOf(resultSet.getString("currency")),
                resultSet.getBigDecimal("balance"),
                AccountStatus.valueOf(resultSet.getString("status")),
                resultSet.getTimestamp("opened_at"),
                resultSet.getTimestamp("closed_at")
        );
    }
}
