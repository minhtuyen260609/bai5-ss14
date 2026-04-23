package com.example.bai5ss14.service;

import com.example.bai5ss14.dto.SystemStatistics;
import com.example.bai5ss14.repository.OrderRepository;
import com.example.bai5ss14.repository.VendorRepository;
import com.example.bai5ss14.repository.WalletRepository;
import org.springframework.stereotype.Service;

@Service
public class ReportingService {

    private final OrderRepository orderRepository;
    private final VendorRepository vendorRepository;
    private final WalletRepository walletRepository;
    private final PaymentAuditService paymentAuditService;

    public ReportingService(
            OrderRepository orderRepository,
            VendorRepository vendorRepository,
            WalletRepository walletRepository,
            PaymentAuditService paymentAuditService
    ) {
        this.orderRepository = orderRepository;
        this.vendorRepository = vendorRepository;
        this.walletRepository = walletRepository;
        this.paymentAuditService = paymentAuditService;
    }

    public SystemStatistics getStatistics() {
        return new SystemStatistics(
                orderRepository.countSuccessfulOrders(),
                orderRepository.totalRevenue(),
                vendorRepository.findAll(),
                walletRepository.findAll(),
                paymentAuditService.findRecent(5)
        );
    }
}
