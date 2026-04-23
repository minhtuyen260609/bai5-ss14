package com.example.bai5ss14.model;

import java.time.LocalDateTime;

public record PaymentAudit(
        long id,
        String orderCode,
        Long vendorId,
        String stage,
        String message,
        LocalDateTime createdAt
) {
}
