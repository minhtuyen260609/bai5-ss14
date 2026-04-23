package com.example.bai5ss14.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderRecord(
        long id,
        String orderCode,
        long walletId,
        BigDecimal totalAmount,
        String status,
        LocalDateTime createdAt
) {
}
