package ru.course.minibank.dao.jdbc;

import ru.course.minibank.config.JdbcConnectionFactory;
import ru.course.minibank.domain.Account;
import ru.course.minibank.domain.AccountStatus;
import ru.course.minibank.domain.Client;
import ru.course.minibank.domain.Transfer;
import ru.course.minibank.domain.TransferStatus;
import ru.course.minibank.dto.TransferHistoryDto;
import ru.course.minibank.exception.InvalidTransferException;
import ru.course.minibank.repository.TransferRepository;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class JdbcTransferRepository implements TransferRepository {

    private final static String SELECT_TRANSFER_WITH_ACCOUNTS_SQL =
            """
            SELECT t.id AS transfer_id, t.from_account_id, t.to_account_id, t.amount, t.status, t.comment, t.created_at,
                       fa.id AS from_id, fa.client_id AS from_client_id, fa.account_number AS from_account_number, fa.currency AS from_currency,
                       fa.balance AS from_balance, fa.status AS from_status, fa.opened_at AS from_opened_at, fa.closed_at AS from_closed_at,
                       ta.id AS to_id, ta.client_id AS to_client_id, ta.account_number AS to_account_number, ta.currency AS to_currency,
                       ta.balance AS to_balance, ta.status AS to_status, ta.opened_at AS to_opened_at, ta.closed_at AS to_closed_at
                FROM transfers t
                JOIN accounts fa ON t.from_account_id = fa.id
                JOIN accounts ta ON t.to_account_id = ta.id
            """;

    private final JdbcAccountRepository accountRepository;

    public JdbcTransferRepository(JdbcAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }


    @Override
    public Transfer save(Transfer transfer) {
        final String saveSql = """
                INSERT INTO transfers (from_account_id, to_account_id, amount, status, comment, created_at)
                VALUES (?, ?, ?, ?, ?, ?);
                """;
        var connection = JdbcConnectionFactory.getCurrentConnection();
        try (var preparedStatement = connection.prepareStatement(saveSql, Statement.RETURN_GENERATED_KEYS)) {
            preparedStatement.setLong(1, transfer.getFromAccount().getId());
            preparedStatement.setLong(2, transfer.getToAccount().getId());
            preparedStatement.setBigDecimal(3, transfer.getAmount());
            preparedStatement.setString(4, transfer.getStatus().name());
            preparedStatement.setString(5, transfer.getComment());
            preparedStatement.setTimestamp(6, transfer.getCreatedAt());
            preparedStatement.executeUpdate();

            var keys = preparedStatement.getGeneratedKeys();
            if (!keys.next()) {
                throw new InvalidTransferException("Не удалось сохранить перевод в таблицу");
            }
            transfer.setId(keys.getLong("id"));

            return transfer;
        } catch (SQLException e) {
            throw new InvalidTransferException("Ошибка при сохранении перевода в БД", e);
        }
    }

    @Override
    public List<Transfer> findByAccountId(Long accountId) {
        final String findByAccountIdSql = SELECT_TRANSFER_WITH_ACCOUNTS_SQL + """
                WHERE t.from_account_id = ? OR t.to_account_id = ?
                ORDER BY t.created_at DESC;
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(findByAccountIdSql)) {
                preparedStatement.setLong(1, accountId);
                preparedStatement.setLong(2, accountId);
                var resultSet = preparedStatement.executeQuery();

                List<Transfer> resultList = new ArrayList<>();
                while (resultSet.next()) {
                    resultList.add(mapTransfer(resultSet));
                }
                connection.commit();
                return resultList;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new InvalidTransferException("Не удалось найти перевод по accountId = " + accountId, e);
        }
    }

    @Override
    public List<Transfer> findOutgoingTransfers(Long accountId) {
        final String findOutgoingTransfersSql = SELECT_TRANSFER_WITH_ACCOUNTS_SQL + """
                WHERE t.from_account_id = ?
                ORDER BY t.created_at DESC;
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(findOutgoingTransfersSql)) {
                preparedStatement.setLong(1, accountId);
                var resultSet = preparedStatement.executeQuery();

                List<Transfer> resultList = new ArrayList<>();
                while (resultSet.next()) {
                    resultList.add(mapTransfer(resultSet));
                }
                connection.commit();
                return resultList;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new InvalidTransferException("Не удалось найти исходящих переводов, accountId = " + accountId, e);
        }
    }

    @Override
    public List<Transfer> findIncomingTransfers(Long accountId) {
        final String findIncomingTransfersSql = SELECT_TRANSFER_WITH_ACCOUNTS_SQL + """
                WHERE t.to_account_id = ?
                ORDER BY t.created_at DESC;
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(findIncomingTransfersSql)) {
                preparedStatement.setLong(1, accountId);
                var resultSet = preparedStatement.executeQuery();

                List<Transfer> resultList = new ArrayList<>();
                while (resultSet.next()) {
                    resultList.add(mapTransfer(resultSet));
                }
                connection.commit();
                return resultList;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new InvalidTransferException("Не удалось найти входящих переводов, accountId = " + accountId, e);
        }
    }

    @Override
    public List<Transfer> findSuccessfulTransfers() {
        final String findSuccessfulTransfersSql = SELECT_TRANSFER_WITH_ACCOUNTS_SQL + """
                WHERE t.status = 'SUCCESS'
                ORDER BY t.created_at DESC;
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(findSuccessfulTransfersSql)) {
                var resultSet = preparedStatement.executeQuery();

                List<Transfer> resultList = new ArrayList<>();
                while (resultSet.next()) {
                    resultList.add(mapTransfer(resultSet));
                }
                connection.commit();
                return resultList;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new InvalidTransferException("Не удалось найти переводов со статусом SUCCESS", e);
        }
    }

    @Override
    public BigDecimal getTotalOutgoingAmount(Long accountId) {
        final String getTotalOutgoingAmountSql = """
                SELECT COALESCE(sum(amount), 0) as sum_amount
                FROM transfers
                WHERE from_account_id = ? AND status = 'SUCCESS';
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(getTotalOutgoingAmountSql)) {
                preparedStatement.setLong(1, accountId);
                var resultSet = preparedStatement.executeQuery();
                resultSet.next();
                var sumAmount = resultSet.getBigDecimal("sum_amount");
                connection.commit();
                return sumAmount;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось посчитать сумму исходящих переводов, accountId = " + accountId, e);
        }
    }

    @Override
    public BigDecimal getTotalIncomingAmount(Long accountId) {
        final String getTotalIncomingAmountSql = """
                SELECT COALESCE(sum(amount), 0) AS sum_amount
                FROM transfers
                WHERE to_account_id = ? AND status = 'SUCCESS';
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(getTotalIncomingAmountSql)) {
                preparedStatement.setLong(1, accountId);
                var resultSet = preparedStatement.executeQuery();
                resultSet.next();
                var sumAmount = resultSet.getBigDecimal("sum_amount");
                connection.commit();
                return sumAmount;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось посчитать сумму входящих переводов, accountId = " + accountId, e);
        }
    }

    @Override
    public List<Transfer> findTransfersWithoutComment() {
        final String findTransfersWithoutCommentSql = SELECT_TRANSFER_WITH_ACCOUNTS_SQL + """
                WHERE t.comment IS NULL
                ORDER BY t.created_at DESC;
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(findTransfersWithoutCommentSql)) {
                var resultSet = preparedStatement.executeQuery();
                List<Transfer> list = new ArrayList<>();
                while (resultSet.next()) {
                    list.add(mapTransfer(resultSet));
                }
                connection.commit();
                return list;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось найти переводы без комментариев", e);
        }
    }

    @Override
    public List<Transfer> findLargeTransfers(BigDecimal minAmount) {
        final String findLargeTransfersSql = SELECT_TRANSFER_WITH_ACCOUNTS_SQL + """
                WHERE t.amount > ?
                ORDER BY t.created_at DESC;
                """;
        try (var connection = JdbcConnectionFactory.getConnection()) {
            connection.setAutoCommit(false);
            try (var preparedStatement = connection.prepareStatement(findLargeTransfersSql)) {
                preparedStatement.setBigDecimal(1, minAmount);
                var resultSet = preparedStatement.executeQuery();

                List<Transfer> list = new ArrayList<>();
                while (resultSet.next()) {
                    list.add(mapTransfer(resultSet));
                }
                connection.commit();
                return list;

            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Не удалось найти переводы с суммой больше, чем " + minAmount, e);
        }
    }

    @Override
    public List<TransferHistoryDto> findAccountTransferHistory(String accountNumber) {
        final String printAccountTransferHistorySql = """
                SELECT t.created_at, fa.account_number AS fa_account_number, ta.account_number AS ta_account_number, t.amount, t.status, t.comment,
                       CASE
                           WHEN fa.account_number = ? THEN 'OUTCOME'
                           WHEN ta.account_number = ? THEN 'INCOME'
                           END AS operation_type
                FROM transfers t
                JOIN accounts fa ON t.from_account_id = fa.id
                JOIN accounts ta ON t.to_account_id = ta.id
                WHERE fa.account_number = ? OR ta.account_number = ?
                ORDER BY t.created_at DESC;
                """;
        try (var connection = JdbcConnectionFactory.getConnection();
             var preparedStatement = connection.prepareStatement(printAccountTransferHistorySql)) {

            preparedStatement.setString(1, accountNumber);
            preparedStatement.setString(2, accountNumber);
            preparedStatement.setString(3, accountNumber);
            preparedStatement.setString(4, accountNumber);

            var resultSet = preparedStatement.executeQuery();
            List<TransferHistoryDto> resultList = new ArrayList<>();
            while (resultSet.next()) {
                resultList.add(new TransferHistoryDto(
                        resultSet.getTimestamp("created_at"),
                        resultSet.getString("operation_type"),
                        resultSet.getString("fa_account_number"),
                        resultSet.getString("ta_account_number"),
                        resultSet.getBigDecimal("amount"),
                        TransferStatus.valueOf(resultSet.getString("status")),
                        resultSet.getString("comment")
                ));
            }
            return resultList;
        } catch (SQLException e) {
            throw new RuntimeException("Ошибка при поиске истории переводов, связанных со счетом с номером " + accountNumber, e);
        }
    }

    private Transfer mapTransfer(ResultSet resultSet) throws SQLException {
        Client fromClient = new Client();
        fromClient.setId(resultSet.getLong("from_client_id"));
        Client toClient = new Client();
        toClient.setId(resultSet.getLong("to_client_id"));
        return new Transfer(
                resultSet.getLong("transfer_id"),
                new Account(
                        resultSet.getLong("from_id"),
                        fromClient,
                        resultSet.getString("from_account_number"),
                        Account.Currency.valueOf(resultSet.getString("from_currency")),
                        resultSet.getBigDecimal("from_balance"),
                        AccountStatus.valueOf(resultSet.getString("from_status")),
                        resultSet.getTimestamp("from_opened_at"),
                        resultSet.getTimestamp("from_closed_at")
                ),
                new Account(
                        resultSet.getLong("to_id"),
                        toClient,
                        resultSet.getString("to_account_number"),
                        Account.Currency.valueOf(resultSet.getString("to_currency")),
                        resultSet.getBigDecimal("to_balance"),
                        AccountStatus.valueOf(resultSet.getString("to_status")),
                        resultSet.getTimestamp("to_opened_at"),
                        resultSet.getTimestamp("to_closed_at")
                ),
                resultSet.getBigDecimal("amount"),
                TransferStatus.valueOf(resultSet.getString("status")),
                resultSet.getString("comment"),
                resultSet.getTimestamp("created_at")
        );
    }

    public JdbcAccountRepository getAccountRepository() {
        return accountRepository;
    }
}