package ru.course.minibank.dao.hibernate;

import org.hibernate.graph.GraphSemantic;
import ru.course.minibank.domain.Transfer;
import ru.course.minibank.dto.TransferHistoryDto;
import ru.course.minibank.exception.InvalidTransferException;
import ru.course.minibank.repository.TransferRepository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static ru.course.minibank.config.HibernateUtil.getSessionFactory;

public class HibernateTransferRepository implements TransferRepository {
    @Override
    public Transfer save(Transfer transfer) {
        var session = getSessionFactory().getCurrentSession();
        try {
            session.persist(transfer);
            return transfer;
        } catch (RuntimeException e) {
            throw new InvalidTransferException("Ошибка при сохранении перевода в БД", e);
        }
    }

    @Override
    public List<Transfer> findByAccountId(Long accountId) {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                                SELECT t
                                FROM Transfer t
                                JOIN FETCH t.fromAccount
                                JOIN FETCH t.toAccount
                                WHERE t.fromAccount.id = :accountId OR t.toAccount.id = :accountId
                                ORDER BY t.createdAt DESC
                    """, Transfer.class)
                    .setParameter("accountId", accountId)
                    .list();
        }
    }

    @Override
    public List<Transfer> findOutgoingTransfers(Long accountId) {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                                SELECT t
                                FROM Transfer t
                                JOIN FETCH t.fromAccount fr
                                JOIN FETCH t.toAccount
                                WHERE fr.id = :accountId
                                ORDER BY t.createdAt DESC
                                """, Transfer.class)
                    .setParameter("accountId", accountId)
                    .list();
        }
    }

    @Override
    public List<Transfer> findIncomingTransfers(Long accountId) {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                                SELECT t
                                FROM Transfer t
                                JOIN FETCH t.toAccount to
                                JOIN FETCH t.fromAccount
                                WHERE to.id = :accountId
                                ORDER BY t.createdAt DESC
                                """, Transfer.class)
                    .setParameter("accountId", accountId)
                    .list();
        }
    }

    @Override
    public List<Transfer> findSuccessfulTransfers() {
        try (var session = getSessionFactory().openSession()) {
            var query = session.createQuery("""
                                SELECT t
                                FROM Transfer t
                                WHERE t.status = 'SUCCESS'
                                ORDER BY t.createdAt DESC
                                """, Transfer.class);
            query.setHint(GraphSemantic.FETCH.getJakartaHintName(), session.getEntityGraph("withAccounts"));
            return query.list();
        }
    }

    @Override
    public BigDecimal getTotalOutgoingAmount(Long accountId) {
        try (var session = getSessionFactory().openSession()) {
            var resultDouble = session.createQuery("""
                                SELECT sum(amount)
                                FROM Transfer t
                                WHERE t.fromAccount.id = :accountId AND t.status = 'SUCCESS'
                                """, BigDecimal.class)
                    .setParameter("accountId", accountId)
                    .getSingleResult();

            return resultDouble != null ? resultDouble : BigDecimal.ZERO;
        }
    }

    @Override
    public BigDecimal getTotalIncomingAmount(Long accountId) {
        try (var session = getSessionFactory().openSession()) {
            var resultDouble = session.createQuery("""
                                SELECT sum(amount)
                                FROM Transfer t
                                WHERE t.toAccount.id = :accountId AND t.status = 'SUCCESS'
                                """, BigDecimal.class)
                    .setParameter("accountId", accountId)
                    .getSingleResult();

            return resultDouble != null ? resultDouble : BigDecimal.ZERO;
        }
    }

    @Override
    public List<Transfer> findTransfersWithoutComment() {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                                SELECT t
                                FROM Transfer t
                                WHERE t.comment IS NULL
                                ORDER BY t.createdAt DESC
                                """, Transfer.class)
                    .setHint(GraphSemantic.FETCH.getJakartaHintName(), session.getEntityGraph("withAccounts"))
                    .list();

        }
    }

    @Override
    public List<Transfer> findLargeTransfers(BigDecimal minAmount) {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                                SELECT t
                                FROM Transfer t
                                WHERE t.amount > :minAmount
                                ORDER BY t.createdAt DESC
                                """, Transfer.class)
                    .setParameter("minAmount", minAmount)
                    .setHint(GraphSemantic.FETCH.getJakartaHintName(), session.getEntityGraph("withAccounts"))
                    .list();

        }
    }

    @Override
    public List<TransferHistoryDto> findAccountTransferHistory(String accountNumber) {
        try (var session = getSessionFactory().openSession()) {
            List<Transfer> list = session.createQuery("""
                        SELECT t
                        FROM Transfer t
                        JOIN FETCH t.fromAccount fa
                        JOIN FETCH t.toAccount ta
                        WHERE fa.accountNumber = :accountNumber OR ta.accountNumber = :accountNumber
                        ORDER BY t.createdAt DESC
                        """, Transfer.class)
                    .setParameter("accountNumber", accountNumber)
                    .list();
            List<TransferHistoryDto> resultList = new ArrayList<>();
            for (Transfer transfer: list) {
                resultList.add(new TransferHistoryDto(
                        transfer.getCreatedAt(),
                        transfer.getFromAccount().getAccountNumber().equals(accountNumber) ? "OUTCOME" : "INCOME",
                        transfer.getFromAccount().getAccountNumber(),
                        transfer.getToAccount().getAccountNumber(),
                        transfer.getAmount(),
                        transfer.getStatus(),
                        transfer.getComment()
                ));
            }
            return resultList;
        }
    }
}
