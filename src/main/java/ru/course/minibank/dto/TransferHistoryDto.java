package ru.course.minibank.dto;

import ru.course.minibank.domain.TransferStatus;

import java.math.BigDecimal;
import java.sql.Timestamp;

public record TransferHistoryDto(Timestamp createdAt,
                                 String operationType,
                                 String fromAccountNumber,
                                 String toAccountNumber,
                                 BigDecimal amount,
                                 TransferStatus status,
                                 String comment) {
}
