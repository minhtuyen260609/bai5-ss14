package com.example.bai5ss14.dto;

import java.math.BigDecimal;
import java.util.List;

public record CheckoutResult(
        boolean success,
        String orderCode,
        String message,
        BigDecimal totalAmount,
        List<VendorCharge> vendorCharges
) {
}
