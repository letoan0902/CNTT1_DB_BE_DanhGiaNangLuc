# Bài làm CinemaBox – Database + Backend

Họ tên: Lê Phú Toàn
Mã sinh viên:
Lớp: CNTT1

## Pha 1 (không dùng AI)

Tự đánh dấu phần đã xong trước mốc 1 (chỉ để GV tham khảo, không thay cho kết quả chấm):

- [x] I1  - [x] I2  - [x] I3  - [x] Endpoint GET /api/showtimes/{id}
- [x] F1  - [x] F2  - [x] F3  - [x] API khách hàng (tạo, xem, danh sách, validate, lỗi)

Ghi chú (nếu có): Chưa validate regex phone

## Pha 2 (được dùng AI)

### Cách bạn chống bán vượt số ghế khi nhiều người đặt cùng lúc

Em dùng Pessimistic Locking với `@Lock(PESSIMISTIC_WRITE)` trên query `findByIdForUpdate` trong `ShowtimeRepository`. Khi một request đặt vé, nó sẽ lock row của suất chiếu đó trong DB, các request khác phải chờ cho đến khi transaction đầu tiên hoàn tất. Như vậy sẽ không có 2 request cùng đọc `available_seats` cũ rồi cùng trừ, tránh bán vượt. Ngoài ra em còn thêm CHECK constraint `available_seats >= 0` trong schema.sql để DB từ chối nếu giá trị âm. Em kiểm chứng bằng unit test gọi API đặt vé vượt số ghế sẽ trả 409 NOT_ENOUGH_SEATS.

### Cách bạn hoàn tác khi thanh toán lỗi

Trong BookingService, em gọi `paymentGateway.charge()` trước khi lưu booking và trừ ghế. Nếu thanh toán ném `PaymentFailedException`, transaction sẽ rollback do `@Transactional` — không có gì được lưu vào DB (booking không tạo, available_seats không bị trừ). Em test bằng cách đặt vé với tổng tiền > 1,000,000 VND (vượt hạn mức FakePaymentGateway), API trả 402, sau đó đặt vé hợp lệ cùng suất chiếu vẫn thành công → chứng tỏ ghế không bị trừ.

### Test bạn đã viết (tên lớp, tên test, mỗi test kiểm tra điều gì)

Lớp `BookingServiceTest` (integration test với MockMvc):

1. `datVeHopLe_tra201` — Đặt vé thành công, trả 201 CONFIRMED với paymentRef
2. `khachGold_giamGia10PhanTram` — Khách GOLD được giảm 10%, totalAmount = price × qty × 0.9
3. `khongDuGhe_tra409` — Đặt vé vượt số ghế, trả 409 NOT_ENOUGH_SEATS
4. `thanhToanTuChoi_hoanTac` — Thanh toán > 1 triệu bị từ chối → 402 PAYMENT_FAILED, ghế không bị trừ
5. `duLieuSai_tra400` — Body null fields → 400 VALIDATION_FAILED
6. `khachKhongTonTai_tra404` — Customer không tồn tại → 404 NOT_FOUND
7. `huyVe_traLaiGhe` — Hủy vé CONFIRMED → trả CANCELLED, hủy lần 2 → 409 INVALID_STATE

### Nhật ký dùng AI

| # | Bạn hỏi AI điều gì | AI gợi ý gì | Bạn giữ / sửa / bỏ, vì sao |
|---|---|---|---|
| 1 | Cách xử lý concurrent booking trong Spring Boot | Dùng Pessimistic Lock với `@Lock(PESSIMISTIC_WRITE)` trên repository query | Giữ, vì cách này đơn giản và chắc chắn hơn Optimistic Lock cho bài toán đặt vé |
| 2 | Cách tính giảm giá cho GOLD member | Dùng `Math.floor(totalAmount * 0.9)` rồi cast sang long | Giữ, nhưng em đổi thứ tự tính (nhân trước chia sau) để tránh mất số lẻ |
| 3 | Cách rollback khi payment fail | Đặt `paymentGateway.charge()` trước khi save booking, nếu throw exception thì `@Transactional` tự rollback | Giữ, hợp lý vì chưa persist gì nên không cần hoàn tác thủ công |
