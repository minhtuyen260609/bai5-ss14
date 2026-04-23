package com.example.bai5ss14.dto;

import java.math.BigDecimal;

public record VendorCharge(long vendorId, String vendorName, BigDecimal totalAmount, int totalItems) {
}
