package com.example.bai5ss14.service;

import com.example.bai5ss14.dto.CartItemRequest;
import com.example.bai5ss14.dto.CheckoutResult;
import com.example.bai5ss14.dto.LockedCartLine;
import com.example.bai5ss14.dto.OperationResult;
import com.example.bai5ss14.dto.VendorCharge;
import com.example.bai5ss14.model.Product;
import com.example.bai5ss14.model.Wallet;
import com.example.bai5ss14.repository.OrderDetailRepository;
import com.example.bai5ss14.repository.OrderRepository;
import com.example.bai5ss14.repository.ProductRepository;
import com.example.bai5ss14.repository.WalletRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class CheckoutService {

    private static final DateTimeFormatter ORDER_CODE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final WalletRepository walletRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final OrderDetailRepository orderDetailRepository;
    private final VendorSettlementService vendorSettlementService;
    private final PaymentAuditService paymentAuditService;

    public CheckoutService(
            WalletRepository walletRepository,
            ProductRepository productRepository,
            OrderRepository orderRepository,
            OrderDetailRepository orderDetailRepository,
            VendorSettlementService vendorSettlementService,
            PaymentAuditService paymentAuditService
    ) {
        this.walletRepository = walletRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.orderDetailRepository = orderDetailRepository;
        this.vendorSettlementService = vendorSettlementService;
        this.paymentAuditService = paymentAuditService;
    }

    @Transactional
    public CheckoutResult checkout(long walletId, List<CartItemRequest> requests) {
        String orderCode = generateOrderCode(walletId);
        paymentAuditService.record(orderCode, null, "STARTED", "Bat dau giao dich tong.");

        OperationResult<Map<Long, Integer>> normalizedItems = normalizeRequests(requests);
        if (!normalizedItems.success()) {
            return rollback(orderCode, normalizedItems.message());
        }

        Optional<Wallet> wallet = walletRepository.findByIdForUpdate(walletId);
        if (wallet.isEmpty()) {
            return rollback(orderCode, "Khong tim thay vi co ma " + walletId + ".");
        }

        OperationResult<List<LockedCartLine>> lockedCartLines = lockAndValidateProducts(normalizedItems.data());
        if (!lockedCartLines.success()) {
            return rollback(orderCode, lockedCartLines.message());
        }

        List<LockedCartLine> lockedLines = lockedCartLines.data();
        BigDecimal totalAmount = lockedLines.stream()
                .map(LockedCartLine::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        if (wallet.get().balance().compareTo(totalAmount) < 0) {
            return rollback(orderCode, "So du vi khong du de thanh toan don hang.");
        }

        Map<Long, List<LockedCartLine>> linesByVendor = groupByVendor(lockedLines);
        List<VendorCharge> vendorCharges = new ArrayList<>();

        for (Map.Entry<Long, List<LockedCartLine>> entry : linesByVendor.entrySet()) {
            long vendorId = entry.getKey();
            String vendorName = entry.getValue().getFirst().product().vendorName();
            paymentAuditService.record(orderCode, vendorId, "VENDOR_START", "Bat dau xu ly vendor " + vendorName + ".");

            OperationResult<VendorCharge> chargeResult = vendorSettlementService.settle(vendorId, entry.getValue());
            if (!chargeResult.success()) {
                return rollback(orderCode, chargeResult.message());
            }

            vendorCharges.add(chargeResult.data());
            paymentAuditService.record(orderCode, vendorId, "VENDOR_SUCCESS", "Vendor " + vendorName + " xu ly thanh cong.");
        }

        walletRepository.subtractBalance(walletId, totalAmount);
        Long orderId = orderRepository.insert(orderCode, walletId, totalAmount, "SUCCESS");
        if (orderId == null) {
            return rollback(orderCode, "Khong the tao order.");
        }

        orderDetailRepository.insertBatch(orderId, lockedLines);
        paymentAuditService.record(orderCode, null, "COMMITTED", "Thanh toan hoan tat va da commit.");
        return new CheckoutResult(true, orderCode, "Thanh toan thanh cong.", totalAmount, vendorCharges);
    }

    private OperationResult<Map<Long, Integer>> normalizeRequests(List<CartItemRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return OperationResult.failure("Gio hang trong, khong the thanh toan.");
        }

        Map<Long, Integer> normalized = new LinkedHashMap<>();
        for (CartItemRequest request : requests) {
            if (request.productId() <= 0) {
                return OperationResult.failure("Ma san pham phai lon hon 0.");
            }
            if (request.quantity() <= 0) {
                return OperationResult.failure("So luong phai lon hon 0.");
            }
            normalized.merge(request.productId(), request.quantity(), Integer::sum);
        }
        return OperationResult.success("Gio hang hop le.", normalized);
    }

    private OperationResult<List<LockedCartLine>> lockAndValidateProducts(Map<Long, Integer> normalizedItems) {
        List<LockedCartLine> lockedLines = new ArrayList<>();
        List<Long> sortedIds = normalizedItems.keySet().stream()
                .sorted(Comparator.naturalOrder())
                .toList();

        for (Long productId : sortedIds) {
            Optional<Product> product = productRepository.findByIdForUpdate(productId);
            if (product.isEmpty()) {
                return OperationResult.failure("San pham " + productId + " khong ton tai hoac da bi xoa.");
            }

            if (!product.get().active()) {
                return OperationResult.failure("San pham " + product.get().name() + " hien dang ngung ban.");
            }

            int quantity = normalizedItems.get(productId);
            BigDecimal lineTotal = product.get().price().multiply(BigDecimal.valueOf(quantity));
            lockedLines.add(new LockedCartLine(product.get(), quantity, lineTotal));
        }

        return OperationResult.success("Khoa gio hang thanh cong.", lockedLines);
    }

    private Map<Long, List<LockedCartLine>> groupByVendor(List<LockedCartLine> lines) {
        Map<Long, List<LockedCartLine>> grouped = new LinkedHashMap<>();
        for (LockedCartLine line : lines) {
            grouped.computeIfAbsent(line.product().vendorId(), ignored -> new ArrayList<>()).add(line);
        }
        return grouped;
    }

    private CheckoutResult rollback(String orderCode, String message) {
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        paymentAuditService.record(orderCode, null, "ROLLBACK", message);
        return new CheckoutResult(false, orderCode, message, BigDecimal.ZERO, List.of());
    }

    private String generateOrderCode(long walletId) {
        return "ORD-" + walletId + "-" + LocalDateTime.now().format(ORDER_CODE_FORMAT);
    }
}
