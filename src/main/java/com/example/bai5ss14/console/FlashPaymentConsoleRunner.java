package com.example.bai5ss14.console;

import com.example.bai5ss14.dto.CartItemRequest;
import com.example.bai5ss14.dto.CheckoutResult;
import com.example.bai5ss14.dto.OperationResult;
import com.example.bai5ss14.dto.SystemStatistics;
import com.example.bai5ss14.dto.VendorCharge;
import com.example.bai5ss14.model.PaymentAudit;
import com.example.bai5ss14.model.Product;
import com.example.bai5ss14.model.Vendor;
import com.example.bai5ss14.model.Wallet;
import com.example.bai5ss14.service.CatalogService;
import com.example.bai5ss14.service.CheckoutService;
import com.example.bai5ss14.service.ReportingService;
import com.example.bai5ss14.service.WalletService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Scanner;

@Component
@ConditionalOnProperty(name = "app.console.enabled", havingValue = "true", matchIfMissing = true)
public class FlashPaymentConsoleRunner implements CommandLineRunner {

    private static final DateTimeFormatter AUDIT_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
    private static final Locale LOCALE_VN = Locale.of("vi", "VN");

    private final WalletService walletService;
    private final CatalogService catalogService;
    private final CheckoutService checkoutService;
    private final ReportingService reportingService;

    public FlashPaymentConsoleRunner(
            WalletService walletService,
            CatalogService catalogService,
            CheckoutService checkoutService,
            ReportingService reportingService
    ) {
        this.walletService = walletService;
        this.catalogService = catalogService;
        this.checkoutService = checkoutService;
        this.reportingService = reportingService;
    }

    @Override
    public void run(String... args) {
        try (Scanner scanner = new Scanner(System.in)) {
            InputReader inputReader = new InputReader(scanner);
            boolean running = true;

            while (running) {
                printHeader();
                printWallets();
                printMenu();

                Integer choice = inputReader.readIntInRange("Chon chuc nang: ", 0, 4);
                if (choice == null) {
                    printInputClosed();
                    break;
                }

                switch (choice) {
                    case 1 -> running = handleDeposit(inputReader);
                    case 2 -> handleViewProducts();
                    case 3 -> running = handleCheckout(inputReader);
                    case 4 -> handleStatistics();
                    case 0 -> {
                        running = false;
                        System.out.println("Da thoat he thong Rikkei Flash-Payment.");
                    }
                    default -> System.out.println("Lua chon khong hop le.");
                }

                if (running) {
                    System.out.println("\nNhan Enter de quay lai menu...");
                    if (!scanner.hasNextLine()) {
                        printInputClosed();
                        break;
                    }
                    scanner.nextLine();
                }
            }
        }
    }

    private boolean handleDeposit(InputReader inputReader) {
        System.out.println("\n=== NAP TIEN VI ===");
        printWallets();

        Long walletId = inputReader.readLong("Nhap ma vi can nap: ", 1);
        if (walletId == null) {
            return false;
        }

        BigDecimal amount = inputReader.readPositiveMoney("Nhap so tien nap: ");
        if (amount == null) {
            return false;
        }

        OperationResult<Wallet> result = walletService.deposit(walletId, amount);
        if (result.success()) {
            Wallet wallet = result.data();
            System.out.printf("Nap tien thanh cong. So du moi cua %s: %s%n",
                    wallet.customerName(),
                    money(wallet.balance()));
            return true;
        }

        System.out.println("Nap tien that bai: " + result.message());
        return true;
    }

    private void handleViewProducts() {
        System.out.println("\n=== DANH SACH SAN PHAM & KHO ===");
        printProducts();
    }

    private boolean handleCheckout(InputReader inputReader) {
        System.out.println("\n=== THANH TOAN DON HANG DA BEN ===");
        printWallets();

        Long walletId = inputReader.readLong("Nhap ma vi thanh toan: ", 1);
        if (walletId == null) {
            return false;
        }

        printProducts();
        List<CartItemRequest> items = new ArrayList<>();

        while (true) {
            Long productId = inputReader.readLong("Nhap ma san pham (0 de ket thuc gio hang): ", 0);
            if (productId == null) {
                return false;
            }
            if (productId == 0) {
                break;
            }

            Integer quantity = inputReader.readPositiveInt("Nhap so luong: ");
            if (quantity == null) {
                return false;
            }

            items.add(new CartItemRequest(productId, quantity));
            System.out.println("Da them vao gio hang.");
        }

        CheckoutResult result = checkoutService.checkout(walletId, items);
        if (result.success()) {
            System.out.println("\nTrang thai giao dich: THANH CONG");
            System.out.println("Ma don hang: " + result.orderCode());
            System.out.println("Tong thanh toan: " + money(result.totalAmount()));
            for (VendorCharge vendorCharge : result.vendorCharges()) {
                System.out.printf("- %s: %s (%d san pham)%n",
                        vendorCharge.vendorName(),
                        money(vendorCharge.totalAmount()),
                        vendorCharge.totalItems());
            }
            return true;
        }

        System.out.println("\nTrang thai giao dich: ROLLBACK");
        System.out.println("Ly do: " + result.message());
        return true;
    }

    private void handleStatistics() {
        System.out.println("\n=== THONG KE DOANH THU ===");
        SystemStatistics statistics = reportingService.getStatistics();
        System.out.println("So don thanh toan thanh cong: " + statistics.successfulOrders());
        System.out.println("Tong doanh thu toan he thong: " + money(statistics.totalRevenue()));

        System.out.println("\nDoanh thu theo vendor:");
        for (Vendor vendor : statistics.vendors()) {
            System.out.printf("- %-20s %s%n", vendor.name(), money(vendor.revenue()));
        }

        System.out.println("\nSo du vi khach hang:");
        for (Wallet wallet : statistics.wallets()) {
            System.out.printf("- Vi %d | %-16s | %s%n", wallet.id(), wallet.customerName(), money(wallet.balance()));
        }

        System.out.println("\nLich su giao dich gan nhat:");
        for (PaymentAudit audit : statistics.recentAudits()) {
            String vendorInfo = audit.vendorId() == null ? "SYSTEM" : "VENDOR " + audit.vendorId();
            System.out.printf("- [%s] %s | %s | %s | %s%n",
                    audit.createdAt().format(AUDIT_TIME_FORMAT),
                    audit.orderCode(),
                    vendorInfo,
                    audit.stage(),
                    audit.message());
        }
    }

    private void printHeader() {
        System.out.println("\n==================================================");
        System.out.println("        RIKKEI FLASH-PAYMENT CONSOLE");
        System.out.println("==================================================");
    }

    private void printMenu() {
        System.out.println("1. Nap tien vi");
        System.out.println("2. Xem danh sach san pham & kho");
        System.out.println("3. Thanh toan don hang da ben");
        System.out.println("4. Thong ke doanh thu");
        System.out.println("0. Thoat");
    }

    private void printWallets() {
        System.out.println("\nVi khach hang:");
        for (Wallet wallet : walletService.getAllWallets()) {
            System.out.printf("- Vi %d | %-16s | %s%n",
                    wallet.id(),
                    wallet.customerName(),
                    money(wallet.balance()));
        }
    }

    private void printProducts() {
        List<Product> products = catalogService.getAllProducts();
        for (Product product : products) {
            System.out.printf("- SP %d | %-28s | Vendor: %-15s | Gia: %-14s | Ton: %d | %s%n",
                    product.id(),
                    product.name(),
                    product.vendorName(),
                    money(product.price()),
                    product.stock(),
                    product.active() ? "ACTIVE" : "INACTIVE");
        }
    }

    private void printInputClosed() {
        System.out.println("\nLuong nhap da dong. He thong ket thuc an toan.");
    }

    private String money(BigDecimal amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance(LOCALE_VN);
        formatter.setMaximumFractionDigits(0);
        return formatter.format(amount);
    }
}
