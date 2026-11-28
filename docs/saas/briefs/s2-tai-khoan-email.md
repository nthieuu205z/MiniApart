# S2 — Tài khoản qua email, đăng nhập, chuyển tổ chức, tạo tổ chức, rate limit (backend)

**Mục tiêu:** ai cũng tự đăng ký tài khoản bằng email và đặt mật khẩu ở bước xác thực; đăng nhập bằng email (tài khoản cũ vẫn SĐT); người chưa thuộc tổ chức nào nhận token "chưa chọn tổ chức" và tự tạo được tổ chức của mình; người thuộc nhiều tổ chức chuyển qua lại không phải đăng nhập lại; quên mật khẩu qua email; bỏ SMS.

**Đọc trước:** spec §0 (C2, E6, E9), §1.1 (`TAI_KHOAN`, `MA_DUNG_MOT_LAN`), §2, §3, §8, §10, §11; rà soát H9, H15; plan §2. Code S1 đã gộp: `auth/{AuthInterceptor,JwtTokenService,XacThucService,NguoiDungRepository,TaiKhoan}.java`.

**Worktree/nhánh** (sau khi S1 đã gộp vào `saas/spec`): `git worktree add ../Ardo-s2 -b saas/s2-tai-khoan-email saas/spec`.

## Việc
1. `V66__ma_dung_mot_lan.sql`: bảng `MA_DUNG_MOT_LAN` (spec §1.1).
2. Gói `email/`: `EmailGiaoDich`, `ThuGiaoDich`, `BrevoEmail`, `ResendEmail`, `HopThuDev` + 5 mẫu thư spec §8 (text block, bản HTML + text). Chọn bản bằng `ARDO_EMAIL_PROVIDER`. Gửi bất đồng bộ (executor đơn giản) để thời gian phản hồi không lộ email có tồn tại. `HopThuDev` ghi mỗi thư một dòng log bắt đầu bằng `HopThuDev` kèm link.
3. `auth/MaDungMotLanService`: tạo (32 byte `SecureRandom`, lưu sha256, vô hiệu mã cũ cùng mục đích), dùng (một lần, trong transaction, `SELECT … FOR UPDATE`).
4. Endpoint spec §3: `dang-ky` (không có mật khẩu), `xac-thuc-email/xem`, `xac-thuc-email` (đặt mật khẩu + kích hoạt), `quen-mat-khau`, `dat-lai-mat-khau`, `POST /api/to-chuc`. Để S3 cắm "nhận lời mời bằng email đang chờ" vào bước xác thực, gọi một interface `SauXacThucEmail` (mặc định không làm gì) ngay sau khi kích hoạt, trong cùng transaction.
5. Đăng nhập theo spec §2: định danh email hoặc SĐT (chỉ tài khoản cũ); giữ trường `soDienThoai` của `DangNhapRequest` làm bí danh của `dinhDanh`; chọn thành viên theo `chon_luc`; không có thành viên → token không có `nd`. Phản hồi `{token, dangChon}`.
6. Token không thành viên: `AuthInterceptor` cho đúng nhóm mức tài khoản ở spec §2 đi qua, còn lại 403 `{"ma":"CHUA_CHON_TO_CHUC"}`.
7. `POST /api/auth/chuyen-to-chuc`, `GET /api/auth/me` (dạng mới), `GET /api/tai-khoan/to-chuc` (spec §2).
8. Rate limit: một `OncePerRequestFilter` token bucket trong bộ nhớ, khoá theo IP / email / tài khoản + nhóm route: `login` 20/phút/IP; `dang-ky` 5/giờ/IP + 3/giờ/email; `quen-mat-khau` 5/giờ/IP + 3/giờ/email, cách ≥ 60 giây; `xac-thuc-email/xem` 30/phút/IP; `to-chuc` 3/giờ/tài khoản. 429 + `Retry-After`. Comment `shortcut:` như spec §3. Hàm đăng ký nhóm mới dùng chung để S3, S5 thêm nhóm. Turnstile tuỳ chọn khi có `ARDO_TURNSTILE_SECRET`.
9. Job hằng ngày dọn `TAI_KHOAN` `CHO_XAC_THUC` > 7 ngày chưa có thành viên.
10. Gỡ: `POST /api/auth/kich-hoat`, OTP SMS trong `DatLaiMatKhauService`, `LocalMaXacThucController`, `LocalMaXacThucDelivery`, `KichHoatTaiKhoanDelivery*`, `KichHoatTaiKhoanService`, `POST /api/hop-dong/{hopDongId}/nguoi-o-cung/{id}/kich-hoat-tai-khoan` (`NguoiOCungController.java:86` + `NguoiOCungService.kichHoatTaiKhoan`), cùng test của chúng; bỏ dòng tương ứng khỏi bảng mẫu của `TachToChucIntegrationTest`. `QuanLyNguoiDungService` thôi gọi `KichHoatTaiKhoanService` (S3 xoá cả service).
11. `ProductionConfigurationGuard`: prod bắt buộc `ARDO_EMAIL_PROVIDER ≠ log`, có `ARDO_EMAIL_API_KEY`, `ARDO_PUBLIC_URL` là https.
12. `AuthWebConfig.java:21-25`: cập nhật danh sách miễn đăng nhập.
13. `docker-compose.yml` (dịch vụ backend): chuyển tiếp `ARDO_EMAIL_PROVIDER` (mặc định `log`), `ARDO_EMAIL_API_KEY`, `ARDO_EMAIL_FROM`, `ARDO_PUBLIC_URL` (mặc định `http://127.0.0.1:${FRONTEND_PORT:-5173}`).

## File được sửa
`backend/src/main/resources/db/migration/V66__ma_dung_mot_lan.sql`, `backend/src/main/java/com/prj1/ccm/{auth,email,tochuc}/**` (`tochuc/` mới cho `POST /api/to-chuc`), `config/{ProductionConfigurationGuard,RateLimit*}.java`, `nguoidung/QuanLyNguoiDungService.java`, `hopdong/{NguoiOCungService,NguoiOCungController}.java`, `src/main/resources/application.yml` (khoá `app.email.*`, `app.lien-ket.*`), `docker-compose.yml` (chỉ khối environment của backend), test tương ứng + bảng mẫu `TachToChucIntegrationTest`/`DanhMucEndpointTest`.

## Test bắt buộc
- Đăng ký → 202, thư (bắt bằng `HopThuDev`) có link; xem mã → `emailChe`; xác thực + mật khẩu → token **không có** `nd`, tài khoản `HOAT_DONG`.
- Đăng ký lại cùng email đã `HOAT_DONG` → 202 cùng thân phản hồi, không tạo tài khoản mới, có thư "đã có tài khoản"; cùng email đang `CHO_XAC_THUC` → thư mới, mã cũ hết hiệu lực.
- Đăng ký không gửi được mật khẩu (trường `matKhau` trong body bị bỏ qua, tài khoản vẫn chưa có hash).
- Mã dùng lần 2 / hết hạn / sai → 400 cùng một thông điệp.
- `quen-mat-khau` email không tồn tại → 202 giống hệt; đặt lại → token cũ của **mọi** thành viên 401 (`TAI_KHOAN.phien_ban_token` tăng).
- Đăng nhập: email đúng/sai; SĐT của tài khoản cũ được, SĐT liên hệ của tài khoản mới **không** đăng nhập được; khoá sau 5 lần sai vẫn chạy; tài khoản 0 / 1 / 2 thành viên → token không `nd` / đúng thành viên / thành viên có `chon_luc` mới nhất.
- Token không `nd`: mọi handler nghiệp vụ → 403 `CHUA_CHON_TO_CHUC` (thêm danh tính này vào `TachToChucIntegrationTest`); nhóm mức tài khoản → 2xx.
- `chuyen-to-chuc`: thành viên của chính mình → token mới đúng `to_chuc_id`/`vai`; của tài khoản khác, `CHO_DUYET`, `BI_KHOA`, tổ chức bị khoá → 404.
- `POST /api/to-chuc` → tổ chức + CHU + token; lần thứ 4 trong giờ → 429.
- Rate limit: lần thứ 6 `dang-ky` cùng IP → 429.
- DB chỉ chứa sha256, không chứa token gốc (đọc bảng sau khi tạo).
- Guard prod từ chối `ARDO_EMAIL_PROVIDER=log`.

## Nghiệm thu đo được
1. Lệnh backend ở plan §2 quy tắc 5 xanh; ghi số `@Test` trước → sau và số test bị xoá cùng luồng SMS.
2. `grep -rn "guiMaKichHoat\|LocalMaXacThuc\|/kich-hoat\|kich-hoat-tai-khoan" backend/src/main` → 0 dòng.
3. Local: `FRONTEND_PORT=5182 ARDO_EMAIL_PROVIDER=log docker compose -p ardo-s2 up -d --build`; `curl -s -XPOST http://127.0.0.1:5182/api/auth/dang-ky -H 'content-type: application/json' -d '{"hoTen":"Thu","email":"thu@example.com"}'` → 202; `docker compose -p ardo-s2 logs backend | grep HopThuDev` → có link; `curl` `xac-thuc-email` với mã đó + mật khẩu → token; `curl` `POST /api/to-chuc` → token có `nd`. Dán lệnh + kết quả (che token).
4. Đo `quen-mat-khau` có/không có email (20 lượt mỗi bên): chênh trung vị < 20 ms.

## Rủi ro
- Frontend còn gọi `/kich-hoat` và gửi `soDienThoai` tới khi S4 xong: chấp nhận trên nhánh (đã giữ bí danh), không deploy giữa S2 và S4.
- Gỡ endpoint làm đỏ test cũ: xoá cùng test, ghi số test bị xoá.

**Phụ thuộc:** S1. **Song song:** S5, S6. Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do.
