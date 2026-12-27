package ru.course.minibank.repository;

import ru.course.minibank.domain.Transfer;
import ru.course.minibank.dto.TransferHistoryDto;

import java.math.BigDecimal;
import java.util.List;

public interface TransferRepository {

    Transfer save(Transfer transfer);

    List<Transfer> findByAccountId(Long accountId);

    List<Transfer> findOutgoingTransfers(Long accountId);

    List<Transfer> findIncomingTransfers(Long accountId);

    List<Transfer> findSuccessfulTransfers();

    BigDecimal getTotalOutgoingAmount(Long accountId);

    BigDecimal getTotalIncomingAmount(Long accountId);

    List<Transfer> findTransfersWithoutComment();

    List<Transfer> findLargeTransfers(BigDecimal minAmount);

    List<TransferHistoryDto> findAccountTransferHistory(String accountNumber);
}
