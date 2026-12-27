package ru.course.minibank.service;

import ru.course.minibank.domain.Account;
import ru.course.minibank.domain.Client;
import ru.course.minibank.dto.ClientBalanceDto;
import ru.course.minibank.dto.TransferHistoryDto;
import ru.course.minibank.repository.AccountRepository;
import ru.course.minibank.repository.TransferRepository;

import java.math.BigDecimal;
import java.util.List;

public class ReportService {

    public ReportService(AccountRepository accountRepository, TransferRepository transferRepository) {
        this.accountRepository = accountRepository;
        this.transferRepository = transferRepository;
    }

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;

    public void printClientAccountsReport(Long clientId) {
        List<Account> accounts = accountRepository.findAllByClientId(clientId);
        if (accounts.isEmpty()) {
            System.out.println("Счета для клиента с id = " + clientId + " не найдены");
            return;
        }
        System.out.println("ФИО: " + accounts.getFirst().getClient().getFullName());
        for (var row: accounts) {
            System.out.println("---");
            System.out.println("Счет с id = " + row.getId());
            System.out.println("Номер счета: " + row.getAccountNumber());
            System.out.println("Валюта: " + row.getCurrency());
            System.out.println("Баланс: " + row.getBalance());
            System.out.println("Статус счета: " + row.getStatus());
        }
    }

    public void printAccountTransferHistory(String accountNumber) {
        List<TransferHistoryDto> transferHistory = transferRepository.findAccountTransferHistory(accountNumber);
        if (transferHistory.isEmpty()) {
            System.out.println("Переводы связанные со счетом = " + accountNumber + " не найдены");
            return;
        }
        for (var row: transferHistory) {
            System.out.println("---");
            System.out.println("Дата перевода: " + row.createdAt());
            System.out.println("Тип операции: " + row.operationType());
            System.out.println("Счет отправителя: " + row.fromAccountNumber());
            System.out.println("Счет получателя: " + row.toAccountNumber());
            System.out.println("Сумма: " + row.amount());
            System.out.println("Статус: " + row.status());
            System.out.println("Комментарий: " + row.comment());
        }
    }

    public void printClientBalanceSummary() {
        List<ClientBalanceDto> clientBalance = accountRepository.findClientBalanceSummary();
        if (clientBalance.isEmpty()) {
            System.out.println("Информация о балансах клиентов не найдена");
            return;
        }
        for (var row: clientBalance) {
            System.out.println("---");
            System.out.println("ФИО: " + row.fullName());
            System.out.println("Кол-во счетов: " + row.accountCount());
            System.out.println("Общий баланс: " + row.totalBalance());
            System.out.println("Средний баланс: " + row.averageBalance());
        }
    }

    public void printRichClients(BigDecimal minTotalBalance) {
        List<Client> clients = accountRepository.findRichClients(minTotalBalance);
        if (clients.isEmpty()) {
            System.out.println("Клиенты с суммарным балансом больше, чем " + minTotalBalance + " не найдены");
            return;
        }
        for (var row : clients) {
            System.out.println(row);
        }
    }

    public void printAccountsWithTransfers() {
        List<Account> accounts = accountRepository.findAccountsWithTransfers();
        if (accounts.isEmpty()) {
            System.out.println("Не удалось найти счета с переводами");
            return;
        }
        for (var row : accounts) {
            System.out.println(row);
        }
    }

    public AccountRepository getAccountRepository() {
        return accountRepository;
    }

    public TransferRepository getTransferRepository() {
        return transferRepository;
    }
}