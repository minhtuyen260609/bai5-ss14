package com.example.bai5ss14.service;

import com.example.bai5ss14.dto.LockedCartLine;
import com.example.bai5ss14.dto.OperationResult;
import com.example.bai5ss14.dto.VendorCharge;
import com.example.bai5ss14.repository.ProductRepository;
import com.example.bai5ss14.repository.VendorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class VendorSettlementService {

    private final ProductRepository productRepository;
    private final VendorRepository vendorRepository;

    public VendorSettlementService(ProductRepository productRepository, VendorRepository vendorRepository) {
        this.productRepository = productRepository;
        this.vendorRepository = vendorRepository;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public OperationResult<VendorCharge> settle(long vendorId, List<LockedCartLine> lines) {
        BigDecimal total = BigDecimal.ZERO;
        int totalItems = 0;
        String vendorName = lines.getFirst().product().vendorName();

        for (LockedCartLine line : lines) {
            if (line.product().stock() < line.quantity()) {
                return OperationResult.failure("San pham " + line.product().name() + " khong du ton kho.");
            }
            productRepository.decreaseStock(line.product().id(), line.quantity());
            total = total.add(line.lineTotal());
            totalItems += line.quantity();
        }

        vendorRepository.increaseRevenue(vendorId, total);
        VendorCharge vendorCharge = new VendorCharge(vendorId, vendorName, total, totalItems);
        return OperationResult.success("Vendor xu ly thanh cong.", vendorCharge);
    }
}
