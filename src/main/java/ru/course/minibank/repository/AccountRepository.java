package ru.course.minibank.repository;

import ru.course.minibank.domain.Account;
import ru.course.minibank.domain.AccountStatus;
import ru.course.minibank.domain.Client;
import ru.course.minibank.dto.ClientBalanceDto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AccountRepository {

    Optional<Account> findById(Long id);

    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findAllByClientId(Long id);

    List<Account> findActiveAccounts();

    List<Account> findAccountsWithBalanceGreaterThan(BigDecimal amount);

    List<Account> findAccountsByCurrency(String currency);

    List<Account> findBlockedAccounts();

    void updateBalance(Long accountId, BigDecimal amount);

    void updateStatus(Long accountId, AccountStatus status);

    List<ClientBalanceDto> findClientBalanceSummary();

    List<Client> findRichClients(BigDecimal minTotalBalance);

    List<Account> findAccountsWithTransfers();
}
