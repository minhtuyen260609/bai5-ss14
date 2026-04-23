package com.example.bai5ss14.dto;

import com.example.bai5ss14.model.PaymentAudit;
import com.example.bai5ss14.model.Vendor;
import com.example.bai5ss14.model.Wallet;

import java.math.BigDecimal;
import java.util.List;

public record SystemStatistics(
        long successfulOrders,
        BigDecimal totalRevenue,
        List<Vendor> vendors,
        List<Wallet> wallets,
        List<PaymentAudit> recentAudits
) {
}
