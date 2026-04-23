# Rikkei Flash-Payment

Mini console app mô phỏng thanh toán đa bên cho nhiều vendor trong cùng một đơn hàng, xây dựng bằng Spring Boot + JDBC Transaction.

## 1. Kiến trúc hệ thống

### Entity chính

- `Wallet`: ví của khách hàng, lưu số dư để nạp tiền và thanh toán.
- `Vendor`: nhà cung cấp, lưu doanh thu nhận được sau giao dịch thành công.
- `Product`: sản phẩm thuộc một vendor, có `price`, `stock`, `active`.
- `Order` (`customer_orders`): đơn hàng tổng sau khi thanh toán thành công.
- `OrderDetail`: chi tiết các dòng hàng trong đơn, phục vụ thống kê và truy vết.
- `PaymentAudit`: nhật ký transaction để lưu trạng thái `STARTED`, `VENDOR_START`, `VENDOR_SUCCESS`, `COMMITTED`, `ROLLBACK`.

### Phân lớp

- `console`: giao diện menu, nhận input an toàn và hiển thị trạng thái giao dịch.
- `service`: xử lý nghiệp vụ nạp tiền, thanh toán đa vendor, thống kê.
- `repository`: DAO dùng `JdbcTemplate`, tách biệt khỏi phần UI và business logic.
- `resources/schema.sql`, `data.sql`: khởi tạo schema và dữ liệu mẫu.

## 2. Luồng dữ liệu và transaction

### Data flow

1. Người dùng thao tác từ menu console.
2. `FlashPaymentConsoleRunner` gọi service tương ứng.
3. `CheckoutService` chuẩn hóa giỏ hàng, khóa ví và khóa từng sản phẩm bằng `SELECT ... FOR UPDATE`.
4. Dữ liệu được nhóm theo vendor.
5. Mỗi vendor được xử lý qua `VendorSettlementService`.
6. Nếu tất cả vendor thành công, hệ thống trừ ví, tạo `Order`, tạo `OrderDetail`, commit transaction tổng.
7. Nếu một vendor lỗi, toàn bộ thay đổi nghiệp vụ bị rollback.

### Transaction propagation

- `CheckoutService.checkout(...)`: `@Transactional` mặc định `REQUIRED`.
  Toàn bộ ví, kho, doanh thu vendor, order, order detail cùng nằm trong một transaction tổng để đảm bảo tính nguyên tử.
- `VendorSettlementService.settle(...)`: `@Transactional(propagation = REQUIRED)`.
  Vendor con tham gia cùng transaction cha, nên nếu vendor B lỗi thì thay đổi đã xử lý ở vendor A cũng bị rollback.
- `PaymentAuditService.record(...)`: `@Transactional(propagation = REQUIRES_NEW)`.
  Audit được ghi ở transaction riêng để vẫn giữ log trạng thái kể cả khi transaction chính rollback.

### Vì sao không commit từng vendor bằng `REQUIRES_NEW`

Nếu settlement tiền/kho của từng vendor dùng `REQUIRES_NEW`, vendor A có thể commit trước rồi vendor B mới lỗi, làm sai yêu cầu nguyên tử. Vì vậy `REQUIRES_NEW` chỉ dùng cho audit trail, còn dữ liệu nghiệp vụ chính vẫn đi chung trong transaction tổng.

## 3. Edge cases và rủi ro

Các kịch bản đã được phân tích và xử lý:

1. Khách nhập chữ vào ô số hoặc nhập số âm.
   `InputReader` luôn validate và yêu cầu nhập lại, không làm app crash.
2. Một vendor hết hàng giữa lúc thanh toán.
   Transaction tổng rollback, ví không bị trừ, kho và doanh thu vendor trước đó không bị lệch.
3. Sản phẩm bị ngừng bán hoặc không tồn tại.
   `CheckoutService` chặn trước khi commit, trả về thông báo rõ ràng.
4. Số dư ví không đủ.
   Giao dịch dừng và rollback ngay, không tạo order rác.
5. Luồng nhập bị đóng đột ngột hoặc app chạy qua pipe.
   Console thoát an toàn thay vì ném exception làm crash hệ thống.
6. Context test hoặc app khởi động lại nhiều lần.
   `schema.sql` có `drop table if exists` để reset schema sạch trước khi init dữ liệu.

## 4. Tính nhất quán dữ liệu

- Khóa hàng bằng `FOR UPDATE` để tránh đọc số dư/kho bị race condition.
- Luôn xử lý sản phẩm theo thứ tự `productId` tăng dần để giảm nguy cơ deadlock.
- Không ghi `Order` nếu transaction thất bại.
- Audit vẫn tồn tại sau rollback để phục vụ truy vết.

## 5. Menu chức năng

- `1`: Nạp tiền ví
- `2`: Xem danh sách sản phẩm và tồn kho
- `3`: Thanh toán đơn hàng đa bên
- `4`: Thống kê doanh thu
- `0`: Thoát

## 6. Cách chạy

Yêu cầu:

- Java 21

Lệnh:

```bash
./gradlew bootRun
```

Chạy test:

```bash
./gradlew test
```

## 7. Dữ liệu mẫu

- 2 ví khách hàng
- 3 vendor
- 6 sản phẩm thuộc nhiều vendor khác nhau

Có thể dùng ngay để demo luồng thanh toán đa bên và rollback.
