# S2 — Báo cáo (nhánh `saas/s2-tai-khoan-email`, từ `saas/spec` @a162d7b)

## Kết quả
- Backend test (docker, `./gradlew test`): **791 → 820 test chạy, 0 lỗi, 7 skip** (`@Test` trong source 767 → 796). Xoá 13 `@Test` cùng luồng SMS/kích hoạt (LocalMaXacThucTest 2, KichHoatTaiKhoanKhongCoKenhIntegrationTest 2, DatLaiMatKhauServiceTest 4, 3 test OTP trong AuthAndAppointmentWorkflowIntegrationTest, 2 test kích hoạt trong NguoiDungQuanLyIntegrationTest); thêm 42.
- 3 commit: (1) V66 + gói email + guard + compose, (2) rate limit + Turnstile, (3) luồng tài khoản + gỡ SMS.

## Nghiệm thu
1. Lệnh backend plan §2 quy tắc 5: xanh như trên.
2. `grep -rn "guiMaKichHoat\|LocalMaXacThuc\|/kich-hoat\|kich-hoat-tai-khoan" backend/src/main` → **1 dòng**, không phải 0: `HopDongController.java:117 @PostMapping("/{hopDongId}/kich-hoat")` là kích hoạt **hợp đồng** (không liên quan tài khoản; còn trong `endpoints.txt`). Mọi dòng liên quan tài khoản/SMS đã hết.
3. Chạy local `FRONTEND_PORT=5182 ARDO_EMAIL_PROVIDER=log docker compose -p ardo-s2 up -d --build`:
   - `POST /api/auth/dang-ky {"hoTen":"Thu","email":"thu@example.com"}` → `HTTP 202`
   - `docker compose -p ardo-s2 logs backend | grep HopThuDev` → `HopThuDev den=thu@example.com tieuDe="Xác nhận email để bắt đầu dùng Ardo" lienKet=http://127.0.0.1:5182/xac-thuc-email#ma=<che>`
   - `POST /api/auth/xac-thuc-email {ma, matKhau}` → `{"token":"<che>","thoiHanGiay":1800,"dangChon":null}`; claim: `{tk: 6}` (không có `nd`)
   - `POST /api/to-chuc {"ten":"Nhà trọ Thử"}` → `{"token":"<che>",...,"dangChon":{"nguoiDungId":6,"vaiTro":"CHU","toChuc":{"id":2,"ten":"Nhà trọ Thử"}}}`; claim `{tk:6, nd:6, to_chuc_id:2, vai:CHU}`; `GET /api/toa-nha` token cũ → 403 `CHUA_CHON_TO_CHUC`, token mới → 200.
   - Đã `down -v --rmi local`; stack `miniapart-prj1demo` không đụng tới.
4. `quen-mat-khau` có/không có email, 20 lượt mỗi bên (`TaiKhoanEmailIntegrationTest.quenMatKhau_coVaKhongCoEmail_chenhTrungVi_duoi20ms`): trung vị 4,55 ms vs 3,34 ms, chênh 1,21 ms (< 20 ms).

## Đã làm (theo brief)
V66 (`MA_DUNG_MOT_LAN` + nới `so_dien_thoai_key` 20→300 ký tự để chứa khoá `e:<email>`); `email/` (EmailGiaoDich, ThuGiaoDich, BrevoEmail, ResendEmail, HopThuDev, MauThu 5 mẫu text+HTML đã escape, ThuBatDongBo gửi bất đồng bộ sau commit); `MaDungMotLanService`; 6 endpoint spec §3 + `chuyen-to-chuc`, `me`, `tai-khoan/to-chuc`; `SauXacThucEmail` (S3 cắm, mặc định không có bản nào); đăng nhập `dinhDanh` (bí danh `soDienThoai`) → `{token, thoiHanGiay, dangChon}`; interceptor cho token không `nd`; `RateLimitFilter` (`dangKyNhom(...)` dùng chung cho S3/S5) + Turnstile; job dọn `DonDepDangKyBoDo` (03:15 hằng ngày); `ProductionConfigurationGuard`; `AuthWebConfig`; docker-compose (backend env); gỡ SMS/kích hoạt cũ; `endpoints.txt` thêm nhóm `TAIKHOAN` (endpoint mức tài khoản, không quét tách tổ chức vì trả tên tổ chức của chính người gọi); `TachToChucIntegrationTest` thêm danh tính "token không thành viên" (168 handler → 403 `CHUA_CHON_TO_CHUC`, 4 endpoint mức tài khoản không 401/403).

## Khác brief / cần biết
- Đăng nhập tài khoản mà mọi thành viên bị khoá / tổ chức bị khoá giờ trả 200 với token không `nd` (đúng spec §2 bước 4), trước đây 401. Test `FR_AUT_06_khoaTaiKhoan…` đã sửa; token cũ vẫn 401 ngay.
- Thông điệp đăng nhập sai đổi thành "Email, số điện thoại hoặc mật khẩu không đúng".
- Phản hồi login không còn trường `nguoiDung`; `/api/auth/me` đổi dạng `{taiKhoan, dangChon}` → frontend hiện tại (gọi `/kich-hoat`, đọc `nguoiDung`) hỏng tới S4; không deploy giữa S2 và S4.
- Chưa làm: `GET /api/dev/hop-thu` (spec §8, chỉ profile local; brief không liệt kê); ảnh logo PNG trong thư (thư dùng chữ "Ardo"); `docker-compose.demo/production/server.yml` và `scripts/init-local.ps1` vẫn còn biến `APP_ACTIVATION_DELIVERY_*`/`LOCAL_CODE_DELIVERY` (ngoài danh sách file được sửa, thuộc S7; biến thừa vô hại); bảng `KICH_HOAT_TAI_KHOAN`, `DAT_LAI_MAT_KHAU` giữ nguyên, không còn ghi (spec §1.1).
- Rate limit là bộ nhớ trong tiến trình (`shortcut:` đã ghi trong code); test mặc định tắt (`src/test/resources/application.properties`), `RateLimitIntegrationTest` bật.
- Chạy test dùng volume gradle riêng `gradle-cache-s2` (volume chung bị khoá bởi lô khác chạy đồng thời).
