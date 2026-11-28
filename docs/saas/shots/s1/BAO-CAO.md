# S1 — Báo cáo (dừng sau bước 3)

Nhánh `saas/s1-nen-to-chuc`, 2 commit trên `47ad166` (f6f0080, 6dbbe88). Không push/merge.

## Đã xong
- Bước 1: 8 test đỏ H1,H2,H4,H5,H6,H7,H8 (`tochuc/LoHongToChucIntegrationTest`) đã thấy đỏ trên code cũ (200/204 thay vì 403/404; thiếu bảng TO_CHUC), nay xanh.
- Bước 2: V65 (TO_CHUC + Demo id=1, TAI_KHOAN, FK kép, trigger liên kết chéo/bất biến, backfill, bỏ 4 cột). Mọi INSERT TOA_NHA/NGUOI_THUE/NGUOI_DUNG trong main + test đã sửa; helper `support/TaiKhoanThu`.
- Bước 3: JWT `tk,tkv,nd,ndv,to_chuc_id,vai`; AuthInterceptor 401 lệch claim, 403 TO_CHUC_BI_KHOA, MDC; đăng nhập SĐT qua TAI_KHOAN; vá H1,H2,H3,H4–H8,H10,H13,H17.
- Test thêm: FK PHAN_QUYEN_TOA chéo, trigger HOP_DONG chéo, cấm đổi to_chuc_id/tai_khoan_id, unique 1 tài khoản/1 thành viên/tổ chức, nhật ký còn bất biến, token claim lệch → 401, tổ chức khoá → 403, đăng nhập 5 vai mẫu.

## Test backend: 770 → 784 (7 skip, 0 fail), `gradlew test` trong docker, 7m21s.

## Chưa làm
- Bước 4: `HaiToChucFixture`, `TachToChucIntegrationTest` (quét handler × 8 danh tính × 2 chiều), `DanhMucEndpointTest`. Lô lớn, brief cho phép dừng; làm tiếp ở phiên sau.
- Test migration V65 trên DB demo (số hàng không đổi, tai_khoan_id = id): V65 mới chỉ chạy trên DB test sạch + 5 user V2.
- Nghiệm thu demo 5190: cổng bị `miniapart-prj1demo-frontend-1` (stack khác) chiếm, không dừng nó.
- H9, H11, H12, H18 chưa có test riêng.
- `/api/nguoi-dung` hiện cho CHU dùng (QTHT 403) — tạm tới S3.
