package ru.course.minibank.dto;

import java.math.BigDecimal;

public record ClientBalanceDto(String fullName,
                               Long accountCount,
                               BigDecimal totalBalance,
                               Double averageBalance) {
}
