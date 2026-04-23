package com.example.bai5ss14;

import com.example.bai5ss14.dto.CartItemRequest;
import com.example.bai5ss14.dto.CheckoutResult;
import com.example.bai5ss14.dto.OperationResult;
import com.example.bai5ss14.model.PaymentAudit;
import com.example.bai5ss14.model.Vendor;
import com.example.bai5ss14.model.Wallet;
import com.example.bai5ss14.repository.OrderRepository;
import com.example.bai5ss14.repository.ProductRepository;
import com.example.bai5ss14.repository.VendorRepository;
import com.example.bai5ss14.service.CheckoutService;
import com.example.bai5ss14.service.PaymentAuditService;
import com.example.bai5ss14.service.WalletService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.console.enabled=false")
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class Bai5Ss14ApplicationTests {

    @Autowired
    private CheckoutService checkoutService;

    @Autowired
    private WalletService walletService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private VendorRepository vendorRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PaymentAuditService paymentAuditService;

    @Test
    void contextLoads() {
        assertThat(checkoutService).isNotNull();
    }

    @Test
    void successfulCheckoutShouldUpdateWalletStockRevenueAndOrder() {
        BigDecimal openingWallet = walletBalance(1);
        int openingStockProduct1 = productStock(1);
        int openingStockProduct4 = productStock(4);
        BigDecimal openingVendor1Revenue = vendorRevenue(1);
        BigDecimal openingVendor2Revenue = vendorRevenue(2);

        CheckoutResult result = checkoutService.checkout(1, List.of(
                new CartItemRequest(1, 2),
                new CartItemRequest(4, 1)
        ));

        assertThat(result.success()).isTrue();
        assertThat(result.totalAmount()).isEqualByComparingTo("680000.00");
        assertThat(orderRepository.countAll()).isEqualTo(1);
        assertThat(walletBalance(1)).isEqualByComparingTo(openingWallet.subtract(new BigDecimal("680000.00")));
        assertThat(productStock(1)).isEqualTo(openingStockProduct1 - 2);
        assertThat(productStock(4)).isEqualTo(openingStockProduct4 - 1);
        assertThat(vendorRevenue(1)).isEqualByComparingTo(openingVendor1Revenue.add(new BigDecimal("360000.00")));
        assertThat(vendorRevenue(2)).isEqualByComparingTo(openingVendor2Revenue.add(new BigDecimal("320000.00")));

        List<PaymentAudit> audits = paymentAuditService.findByOrderCode(result.orderCode());
        assertThat(audits).extracting(PaymentAudit::stage)
                .contains("STARTED", "VENDOR_START", "VENDOR_SUCCESS", "COMMITTED");
    }

    @Test
    void failedCheckoutShouldRollbackBusinessChangesButKeepAuditTrail() {
        OperationResult<Wallet> depositResult = walletService.deposit(1, new BigDecimal("20000000.00"));
        assertThat(depositResult.success()).isTrue();

        BigDecimal openingWallet = walletBalance(1);
        int openingStockProduct1 = productStock(1);
        int openingStockProduct5 = productStock(5);
        BigDecimal openingVendor1Revenue = vendorRevenue(1);

        CheckoutResult result = checkoutService.checkout(1, List.of(
                new CartItemRequest(1, 1),
                new CartItemRequest(5, 5)
        ));

        assertThat(result.success()).isFalse();
        assertThat(result.message()).contains("khong du ton kho");
        assertThat(orderRepository.countAll()).isZero();
        assertThat(walletBalance(1)).isEqualByComparingTo(openingWallet);
        assertThat(productStock(1)).isEqualTo(openingStockProduct1);
        assertThat(productStock(5)).isEqualTo(openingStockProduct5);
        assertThat(vendorRevenue(1)).isEqualByComparingTo(openingVendor1Revenue);

        List<PaymentAudit> audits = paymentAuditService.findRecent(10);
        assertThat(audits).extracting(PaymentAudit::stage)
                .contains("STARTED", "VENDOR_SUCCESS", "ROLLBACK");
    }

    private BigDecimal walletBalance(long walletId) {
        Optional<Wallet> wallet = walletService.findWallet(walletId);
        assertThat(wallet).isPresent();
        return wallet.map(Wallet::balance).orElse(BigDecimal.ZERO);
    }

    private int productStock(long productId) {
        assertThat(productRepository.findById(productId)).isPresent();
        return productRepository.findById(productId).map(product -> product.stock()).orElse(-1);
    }

    private BigDecimal vendorRevenue(long vendorId) {
        Optional<Vendor> vendor = vendorRepository.findById(vendorId);
        assertThat(vendor).isPresent();
        return vendor.map(Vendor::revenue).orElse(BigDecimal.ZERO);
    }
}
