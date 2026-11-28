# S1 — Báo cáo (dừng sau bước 3)

Nhánh `saas/s1-nen-to-chuc`, 2 commit trên `47ad166` (f6f0080, 6dbbe88). Không push/merge.

## Đã xong
- Bước 1: 8 test đỏ H1,H2,H4,H5,H6,H7,H8 (`tochuc/LoHongToChucIntegrationTest`) đã thấy đỏ trên code cũ (200/204 thay vì 403/404; thiếu bảng TO_CHUC), nay xanh.
- Bước 2: V65 (TO_CHUC + Demo id=1, TAI_KHOAN, FK kép, trigger liên kết chéo/bất biến, backfill, bỏ 4 cột). Mọi INSERT TOA_NHA/NGUOI_THUE/NGUOI_DUNG trong main + test đã sửa; helper `support/TaiKhoanThu`.
- Bước 3: JWT `tk,tkv,nd,ndv,to_chuc_id,vai`; AuthInterceptor 401 lệch claim, 403 TO_CHUC_BI_KHOA, MDC; đăng nhập SĐT qua TAI_KHOAN; vá H1,H2,H3,H4–H8,H10,H13,H17.
- Test thêm: FK PHAN_QUYEN_TOA chéo, trigger HOP_DONG chéo, cấm đổi to_chuc_id/tai_khoan_id, unique 1 tài khoản/1 thành viên/tổ chức, nhật ký còn bất biến, token claim lệch → 401, tổ chức khoá → 403, đăng nhập 5 vai mẫu.

## Test backend: 770 → 784 (7 skip, 0 fail), `gradlew test` trong docker, 7m21s.

## Lượt 2 — hoàn tất bước 4 + migration demo
- Bước 4: `support/HaiToChucFixture` (2 tổ chức, mỗi bên: toà, 2 phòng, dịch vụ, kỳ, 3 hồ sơ người thuê, 2 hợp đồng, hoá đơn, sự cố gắn thợ M2, thông báo, thông báo chung, ghi chú; 8 danh tính/chiều, M1–M4 là tài khoản hai nơi), `TachToChucIntegrationTest` (**2720 request = 170 handler × 8 × 2 chiều; 0 phản hồi 2xx trên id tổ chức kia; 0 marker lộ; checksum mọi bảng không đổi**), lượt cùng tổ chức (42 GET 2xx; QL có quyền toà 200, QL cùng tổ chức không quyền 403, QL tổ chức khác 404), `DanhMucEndpointTest` + `src/test/resources/tach-to-chuc/endpoints.txt` (170 nghiệp vụ + 10 MIEN).
- Kiểm có răng: đổi cặp quét thành cùng tổ chức → đỏ (`lo marker: A->A NT_A GET /api/cong/hoa-don = 200`…); thêm `@GetMapping("/api/thu-nghiem-chua-khai-bao")` → `Expecting empty but was: ["GET /api/thu-nghiem-chua-khai-bao"]` (đã xoá).
- Test riêng H9, H11, H12, H18 (đã vá từ lượt 1, test xanh).
- **Giới hạn quét (nói thẳng):** thân POST/PUT là `{}` nên nhiều endpoint ghi dừng ở 400 trước tầng quyền; 16 request multipart bị từ chối bằng ngoại lệ; id tài sản/ảnh/thanh toán/báo giá/cảnh báo/lịch hẹn/người ở cùng/PCCC chưa có fixture → id không tồn tại (404 tầm thường). Các lỗ cụ thể đã có H-test riêng. Cần bảng thân mẫu + fixture đủ ở lô sau nếu muốn quét sâu.
- H9 còn dư: kích hoạt tài khoản người ở cùng vẫn báo 409 theo SĐT toàn hệ thống (luồng cũ, unique `uq_tai_khoan_sdt_cu`) → hết khi S2/S3 gỡ luồng SĐT.
- `/api/public/*` (H14) lộ mọi toà → S5.

## Test migration V65 trên dữ liệu demo thật (pg_dump chỉ đọc từ `miniapart-prj1demo-postgres-1`, V64 → V65)
- Nạp dump vào `postgres:17-alpine` tạm (cổng 55440), chạy backend jar từ worktree (profile `local`, không seed) → Flyway "Migrating to version 65" 1 giây, 0 lỗi.
- Số hàng 54 bảng trước/sau: **giống hệt** (diff chỉ: `flyway_schema_history` 54→55, `tai_khoan` mới 70, `to_chuc` mới 1). `nguoi_dung` 70, `toa_nha` 8, `nguoi_thue` 96 giữ nguyên.
- 0 toà / 0 người thuê ngoài `to_chuc_id=1`; mọi `nguoi_dung` không-QTHT `to_chuc_id=1`, QTHT NULL; `count(tai_khoan)=count(nguoi_dung)=70`, `tai_khoan_id=id` cả 70; `dang_cong_khai` đúng cho 8 toà; trigger `trg_nhat_ky_bat_bien` bật lại (`O`).
- Nhật ký: 1 hàng `to_chuc_id NULL` = marker seeder `DEMO_DATASET_READY` (không có toà/thành viên → không gán được; vô hại).
- Đăng nhập backend tạm (mật khẩu demo của seeder): QTHT 0999000001, CHU 0999000011, QUAN_LY 0999000020, THO 0999000031, NGUOI_THUE 0999100001 → đủ 5 vai, token `tk=nd`, `to_chuc_id=1` (QTHT null). CHU thấy 3 toà qua `/api/toa-nha` (có quyền toà). 5 tài khoản V2 (0900000001..06) trong DB demo có mật khẩu khác, không thử được (chỉ kiểm hàng dữ liệu).
- Đã xoá container `ardo-mig-pg`, `ardo-mig-app` và network tạm; stack miniapart-prj1demo không đụng (chỉ `pg_dump`/`psql` đọc).

## Test backend: 784 → 791 (7 skip, 0 fail), `gradlew test` toàn bộ trong docker, exit 0. `@Test` 767 dòng grep (+ parameterized).

## Chưa làm
- Nghiệm thu demo 5190 (compose `ardo-s1-demo`): cổng bị stack khác chiếm, không dừng.
- `/api/nguoi-dung` hiện cho CHU dùng (QTHT 403) — tạm tới S3.
