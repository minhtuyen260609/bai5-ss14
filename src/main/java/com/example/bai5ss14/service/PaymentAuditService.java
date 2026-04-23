package com.example.bai5ss14.service;

import com.example.bai5ss14.model.PaymentAudit;
import com.example.bai5ss14.repository.PaymentAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PaymentAuditService {

    private final PaymentAuditRepository paymentAuditRepository;

    public PaymentAuditService(PaymentAuditRepository paymentAuditRepository) {
        this.paymentAuditRepository = paymentAuditRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String orderCode, Long vendorId, String stage, String message) {
        paymentAuditRepository.insert(orderCode, vendorId, stage, message);
    }

    public List<PaymentAudit> findRecent(int limit) {
        return paymentAuditRepository.findRecent(limit);
    }

    public List<PaymentAudit> findByOrderCode(String orderCode) {
        return paymentAuditRepository.findByOrderCode(orderCode);
    }
}
