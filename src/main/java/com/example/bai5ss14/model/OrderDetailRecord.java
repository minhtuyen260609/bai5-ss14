package com.example.bai5ss14.model;

import java.math.BigDecimal;

public record OrderDetailRecord(
        long id,
        long orderId,
        long productId,
        long vendorId,
        int quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
