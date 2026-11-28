# S2 — Luồng tài khoản + email + rate limit (backend)

**Mục tiêu:** CHU tự đăng ký bằng email, xác thực qua thư; mọi tài khoản khác nhận bằng link mời có hạn; quên mật khẩu qua email; bỏ SMS.

**Đọc trước:** spec §2 (đăng nhập), §3, §8, §11; rà soát H9, H15.

## Việc
1. `V66__ma_dung_mot_lan.sql`: bảng `MA_DUNG_MOT_LAN` (spec §1.1).
2. Gói `email/`: `EmailGiaoDich`, `ThuGiaoDich`, `BrevoEmail`, `ResendEmail`, `HopThuDev` + 4 mẫu thư (spec §8) bằng text block, có bản HTML và text. Chọn bản bằng `ARDO_EMAIL_PROVIDER`. Gửi bất đồng bộ (`@Async` hoặc executor đơn giản) để thời gian phản hồi không lộ email có tồn tại.
3. `auth/MaDungMotLanService`: tạo (32 byte `SecureRandom`, lưu sha256, vô hiệu mã cũ cùng mục đích), dùng (một lần, trong transaction, `SELECT … FOR UPDATE`).
4. Endpoint spec §3: `dang-ky`, `xac-thuc-email`, `loi-moi/xem`, `nhan-tai-khoan`, `quen-mat-khau`, `dat-lai-mat-khau`. Hàm tạo link mời dùng chung `taoLienKetMoi(nguoiDungId, tạo bởi)` để S3 gọi.
5. Đăng nhập theo spec §2: định danh email/SĐT, nhiều tài khoản khớp → `canChonToChuc`; `/me` trả `toChuc`.
6. Rate limit: một `OncePerRequestFilter` token bucket trong bộ nhớ theo IP + nhóm route (`dang-ky` 5/giờ, `quen-mat-khau` 5/giờ, `loi-moi/xem` 30/phút, `login` 20/phút), 429 + `Retry-After`. Comment `shortcut:` như spec §3. Turnstile tuỳ chọn khi có `ARDO_TURNSTILE_SECRET`.
7. Job dọn tổ chức `CHO_XAC_THUC` > 7 ngày (không ghi nhật ký trước khi xác thực, để xoá được).
8. Gỡ: `POST /api/auth/kich-hoat`, OTP SMS trong `DatLaiMatKhauService`, `LocalMaXacThucController`, `LocalMaXacThucDelivery`, `KichHoatTaiKhoanDelivery*`, `KichHoatTaiKhoanService` (cùng test của chúng). `NguoiOCungService.kichHoatTaiKhoan` và `QuanLyNguoiDungService` gọi `taoLienKetMoi` thay cho mã kích hoạt.
9. `ProductionConfigurationGuard`: prod bắt buộc `ARDO_EMAIL_PROVIDER ≠ log`, có `ARDO_EMAIL_API_KEY`, `ARDO_PUBLIC_URL` là https.
10. `AuthWebConfig.java:21-25`: cập nhật danh sách miễn đăng nhập.

## File được sửa
`backend/src/main/resources/db/migration/V66__ma_dung_mot_lan.sql`, `backend/src/main/java/com/prj1/ccm/{auth,email}/**`, `nguoidung/QuanLyNguoiDungService.java`, `hopdong/NguoiOCungService.java`, `config/ProductionConfigurationGuard.java`, `src/main/resources/application.yml` (khoá `app.email.*`, `app.lien-ket.*`), test tương ứng.

## Test bắt buộc
- Đăng ký → 202; thư (bắt bằng `HopThuDev`) có link; xác thực → token, tổ chức `HOAT_DONG`, `dung_thu_den` = hôm nay + 30.
- Đăng ký lại cùng email → 202 cùng thân phản hồi, không tạo tổ chức mới, có thư "đã có tài khoản".
- Mã dùng lần 2 / hết hạn / sai → 400 cùng một thông điệp.
- `quen-mat-khau` email không tồn tại → 202 giống hệt; email có 2 tài khoản ở 2 tổ chức → 1 thư, 2 link.
- Đặt lại mật khẩu → token cũ 401 (`phien_ban_token` tăng).
- Đăng nhập: 0 / 1 / 2 tài khoản khớp; danh sách tổ chức chỉ trả khi mật khẩu đúng; khoá sau 5 lần sai vẫn chạy.
- Rate limit: lần thứ 6 `dang-ky` cùng IP → 429.
- DB chỉ chứa sha256, không chứa token gốc (đọc bảng sau khi tạo).
- Guard prod từ chối `ARDO_EMAIL_PROVIDER=log`.

## Nghiệm thu đo được
1. `./gradlew test` xanh.
2. `grep -rn "guiMaKichHoat\|LocalMaXacThuc\|/kich-hoat" backend/src/main` → 0 dòng.
3. Chạy local với `ARDO_EMAIL_PROVIDER=log`: `curl` đăng ký → link xuất hiện trong log; mở link qua `curl xac-thuc-email` → nhận token. Dán 2 lệnh + kết quả vào báo cáo.
4. Đo thời gian `quen-mat-khau` có/không có email (20 lượt mỗi bên): chênh trung vị < 20 ms.

## Rủi ro
- Xoá luồng SMS làm đỏ test cũ của nó: xoá cùng test, ghi rõ số test bị xoá trong báo cáo.
- Frontend hiện còn gọi `/kich-hoat` tới khi S4 xong: chấp nhận trên nhánh, không deploy giữa S2 và S4.

**Phụ thuộc:** S1. **Song song:** S5, S6.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
