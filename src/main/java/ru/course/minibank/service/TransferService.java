package ru.course.minibank.service;

import ru.course.minibank.config.CustomTransactionManager;
import ru.course.minibank.domain.Account;
import ru.course.minibank.domain.AccountStatus;
import ru.course.minibank.domain.Transfer;
import ru.course.minibank.domain.TransferStatus;
import ru.course.minibank.exception.AccountNotFoundException;
import ru.course.minibank.exception.InvalidTransferException;
import ru.course.minibank.exception.NotEnoughMoneyException;
import ru.course.minibank.repository.AccountRepository;
import ru.course.minibank.repository.TransferRepository;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

public class TransferService {

    public TransferService(AccountRepository accountRepository, TransferRepository transferRepository, CustomTransactionManager customTransactionManager) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
        this.customTransactionManager = customTransactionManager;
    }

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final CustomTransactionManager customTransactionManager;

    public void transfer(String fromAccountNumber, String toAccountNumber, BigDecimal amount, String comment) {
        customTransactionManager.execute(() -> {
            Optional<Account> fromAccount = accountRepository.findByAccountNumber(fromAccountNumber);
            Optional<Account> toAccount = accountRepository.findByAccountNumber(toAccountNumber);

            if (fromAccount.isEmpty()) {
                throw new AccountNotFoundException("Не удалось найти счет отправителя с номером " + fromAccountNumber);
            }
            if (toAccount.isEmpty()) {
                throw new AccountNotFoundException("Не удалось найти счет получателя с номером " + toAccountNumber);
            }
            if (fromAccount.get().getStatus() != AccountStatus.ACTIVE) {
                throw new InvalidTransferException("Не удалось совершить перевод, так как статус счета отправителя " + fromAccount.get().getStatus().name());
            }
            if (toAccount.get().getStatus() != AccountStatus.ACTIVE) {
                throw new InvalidTransferException("Не удалось совершить перевод, так как статус счета получателя " + toAccount.get().getStatus().name());
            }
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidTransferException("Не удалось совершить перевод, так как сумма " + amount + " некорректная");
            }
            if (fromAccountNumber.equals(toAccountNumber)) {
                throw new InvalidTransferException("Не удалось совершить перевод, так как счет отправителя и счет получателя один и тот же - " + fromAccountNumber);
            }
            if (fromAccount.get().getBalance().compareTo(amount) < 0) {
                throw new NotEnoughMoneyException("Не удалось совершить перевод, так как на счете отправителя не хватает денег");
            }
            accountRepository.updateBalance(fromAccount.get().getId(), fromAccount.get().getBalance().subtract(amount));
            accountRepository.updateBalance(toAccount.get().getId(), toAccount.get().getBalance().add(amount));
            transferRepository.save(new Transfer(
                    null,
                    fromAccount.get(),
                    toAccount.get(),
                    amount,
                    TransferStatus.SUCCESS,
                    comment,
                    Timestamp.from(Instant.now())
            ));
        });
    }



    public AccountRepository getAccountRepository() {
        return accountRepository;
    }

    public TransferRepository getTransferRepository() {
        return transferRepository;
    }

    public CustomTransactionManager getCustomTransactionManager() {
        return customTransactionManager;
    }
}
