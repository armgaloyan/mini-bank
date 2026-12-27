package ru.course.minibank.dao.hibernate;

import jakarta.persistence.NoResultException;
import org.hibernate.Hibernate;
import ru.course.minibank.domain.Account;
import ru.course.minibank.domain.AccountStatus;
import ru.course.minibank.domain.Client;
import ru.course.minibank.dto.ClientBalanceDto;
import ru.course.minibank.exception.AccountNotFoundException;
import ru.course.minibank.repository.AccountRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static ru.course.minibank.config.HibernateUtil.getSessionFactory;

public class HibernateAccountRepository implements AccountRepository {

    @Override
    public Optional<Account> findById(Long id) {
        try (var session = getSessionFactory().openSession()) {
            var account = session.find(Account.class, id);
            if (account != null) {
                Hibernate.initialize(account.getClient());
                return Optional.of(account);
            }
            return Optional.empty();
        }
    }

    @Override
    public Optional<Account> findByAccountNumber(String accountNumber) {
        var session = getSessionFactory().getCurrentSession();
        var query = session.createQuery("SELECT a FROM Account a JOIN FETCH a.client WHERE accountNumber = :accountNumber", Account.class);

        query.setParameter("accountNumber", accountNumber);

        var account = query.getSingleResultOrNull();
        if (account == null) {
            return Optional.empty();
        }
        return Optional.of(account);
    }

    @Override
    public List<Account> findAllByClientId(Long id) {
        try (var session = getSessionFactory().openSession()) {
            // JOIN FETCH нужен если выводим всю инфу о Client, если инфа не нужна можно без JOIN используя id из прокси
            return session.createQuery("SELECT a FROM Account a JOIN FETCH a.client c WHERE c.id = :id", Account.class)
                    .setParameter("id", id)
                    .list();
        }
    }

    @Override
    public List<Account> findActiveAccounts() {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("SELECT a FROM Account a JOIN FETCH a.client WHERE a.status = 'ACTIVE'", Account.class)
                    .list();
        }
    }

    @Override
    public List<Account> findAccountsWithBalanceGreaterThan(BigDecimal amount) {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("SELECT a FROM Account a JOIN FETCH a.client WHERE balance > :amount", Account.class)
                    .setParameter("amount", amount)
                    .list();
        }
    }

    @Override
    public List<Account> findAccountsByCurrency(String currency) {
        try (var session = getSessionFactory().openSession()){
            return session.createQuery("SELECT a FROM Account a JOIN FETCH a.client WHERE a.currency = :currency", Account.class)
                    .setParameter("currency", Account.Currency.valueOf(currency))
                    .list();
        }
    }

    @Override
    public List<Account> findBlockedAccounts() {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("SELECT a FROM Account a JOIN FETCH a.client WHERE a.status = 'BLOCKED'", Account.class)
                    .list();
        }
    }

    @Override
    public void updateBalance(Long accountId, BigDecimal amount) {
        var session = getSessionFactory().getCurrentSession();
        int updated = session.createMutationQuery("UPDATE Account SET balance = :amount WHERE id = :accountId")
                .setParameter("amount", amount)
                .setParameter("accountId", accountId)
                .executeUpdate();
        if (updated == 0) {
            throw new AccountNotFoundException("Не удалось найти счет с id = " + accountId);
        }
    }

    @Override
    public void updateStatus(Long accountId, AccountStatus status) {
        try (var session = getSessionFactory().openSession()) {
            session.beginTransaction();

            int updated = session.createMutationQuery("""
                                                UPDATE Account a
                                                SET status = :status,
                                                    closedAt = CASE
                                                        WHEN :status = 'CLOSED' AND closedAt IS NULL THEN now()
                                                        WHEN :status IN ('ACTIVE', 'BLOCKED') THEN null
                                                        ELSE closedAt
                                                    END
                                                WHERE id = :accountId
                                                """)
                    .setParameter("status", status)
                    .setParameter("accountId", accountId)
                    .executeUpdate();
            if (updated == 0) {
                session.getTransaction().rollback();
                throw new AccountNotFoundException("Не удалось найти счет с id = " + accountId);
            }

            session.getTransaction().commit();
        }
    }

    @Override
    public List<ClientBalanceDto> findClientBalanceSummary() {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                        SELECT c.fullName, COUNT(acc.balance), COALESCE(SUM(acc.balance), 0), COALESCE(AVG(acc.balance), 0)
                        FROM Client c
                        LEFT JOIN c.accounts acc
                        GROUP BY c.id
                        """, ClientBalanceDto.class)
                    .list();

        }
    }

    @Override
    public List<Client> findRichClients(BigDecimal minTotalBalance) {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                        SELECT c
                        FROM Client c
                        JOIN c.accounts acc
                        GROUP BY c.id
                        HAVING SUM(acc.balance) > :minTotalBalance
                        """, Client.class)
                    .setParameter("minTotalBalance", minTotalBalance)
                    .list();
        }
    }

    @Override
    public List<Account> findAccountsWithTransfers() {
        try (var session = getSessionFactory().openSession()) {
            return session.createQuery("""
                        SELECT a
                        FROM Account a
                        JOIN FETCH a.client
                        WHERE EXISTS (
                            SELECT 1
                            FROM Transfer
                            WHERE fromAccount.id = a.id OR toAccount.id = a.id
                        )
                        """, Account.class)
                    .list();
        }
    }
}
