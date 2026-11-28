# S1 — Nền tổ chức + migration + lớp chặn + vá lỗ + test chéo tổ chức

**Mục tiêu:** sau lô này, dữ liệu hiện có thuộc tổ chức "Demo", mọi tài khoản thuộc đúng 1 tổ chức (trừ QTHT), và **không endpoint nào** cho người của tổ chức B đọc/sửa dữ liệu của A, có test tự động chứng minh.

**Đọc trước:** spec §1, §2 (phần JWT/TenantContext), §4, §13; rà soát §3–§7.

## Bước (mỗi bước xanh mới sang bước sau)

1. **Test đỏ cho lỗ đang có** (trước khi sửa gì): một test cho mỗi mã H1, H2, H4, H5, H6, H7, H8, tên test chứa mã (`h1_nguoiThueKhongDocDuocBaoGia…`). Chạy thấy đỏ, ghi lại.
2. **Migration `V65__to_chuc.sql`** đúng spec §1.1 (`GOI_CUOC`, `TO_CHUC` + seed Demo id=1) và §1.3 (cột, unique, FK kép, trigger liên kết chéo, trigger cấm đổi `to_chuc_id`, backfill = 1, `TOA_NHA.dang_cong_khai = TRUE` cho dữ liệu cũ). Chưa tạo `MA_DUNG_MOT_LAN` (thuộc S2).
   - `NHAT_KY_THAO_TAC`: `ALTER TABLE … DISABLE TRIGGER trg_nhat_ky_bat_bien` → backfill → `ENABLE`, và mở rộng `gan_toa_nha_nhat_ky()` điền `to_chuc_id`.
   - Sửa mọi câu INSERT vào `TOA_NHA`, `NGUOI_DUNG`, `NGUOI_THUE` trong repository + 3 seeder (`PresentationDemoSeeder`, `DemoDataSeeder`, `ThoBatchDemoSeeder`) và fixture test (6 / 19 / 35 INSERT; PHAN_QUYEN_TOA 60 INSERT tự điền bằng trigger, không cần sửa).
3. **Lớp chặn** (spec §4.1–4.3):
   - `NguoiDung` + `NguoiDungDangNhap` thêm `toChucId` (giữ constructor cũ cho 49 chỗ `new NguoiDung(`), `NguoiDungRepository` đọc cột.
   - `AuthInterceptor`: chặn tổ chức `BI_KHOA` (403 `TO_CHUC_BI_KHOA`), so claim `to_chuc_id` với DB (lệch → 401), MDC `toChuc`/`nguoiDung`.
   - `JwtTokenService.createToken` thêm claim `to_chuc_id`; `TokenClaims` thêm trường.
   - `PhanQuyenToaService`: `kiemTraToaThuocToChuc` (private, 404) gọi đầu `layToaNhaNeuNguoiDungDuocXem`; `kiemTraCungToChuc` (public, 404). `ToaNha`/`ToaNhaRepository` đọc `to_chuc_id`.
   - `DanhMucToaNhaService.tao`: gán `to_chuc_id` của người tạo; báo trùng mã toà chỉ trong tổ chức.
   - Vá: H1, H2 (`QuanLyBaoGiaController` gọi kiểm như `ThoDashboardService.layChungTu:632`), H3 (`DanhSachThoController` lọc tổ chức), H4 (`NguoiThueRepository` :137, :190 thay `NOT EXISTS` bằng `to_chuc_id = ?`), H5/H6 (`kiemTraCungToChuc` trước khi gắn người thuê), H7 (`BangGiaPhongRepository.java:72` thêm `AND phong_id = ?`, 0 dòng → 404), H8 (lọc tổ chức), H10 (`YeuCauSuaChuaService:234`), H11–H13 (bỏ nhánh QTHT đọc nghiệp vụ; `/api/nguoi-dung` QTHT trả 403 tới khi S3 thay), H17 (`TinhHoaDonRepository:303`, `TaoHoaDonHangLoatService:222` lọc tổ chức), H18 (hết nhờ NGUOI_THUE có tổ chức; thêm test).
   - Tạo hồ sơ người thuê (`NguoiThueService`) gán `to_chuc_id` của người tạo.
4. **Test chéo tổ chức** spec §4.4: `support/HaiToChucFixture.java`, `TachToChucIntegrationTest`, `DanhMucEndpointTest`; và test migration: chạy V1→V64 + seeder demo, rồi V65, khẳng định số hàng mọi bảng không đổi và mọi hàng gốc có `to_chuc_id = 1`.

## File được sửa
- `backend/src/main/resources/db/migration/V65__to_chuc.sql` (mới)
- `backend/src/main/java/com/prj1/ccm/`: `nguoidung/NguoiDung.java`, `auth/{NguoiDungDangNhap,NguoiDungRepository,AuthInterceptor,JwtTokenService,ThongTinNguoiDung}.java`, `toanha/{PhanQuyenToaService,ToaNha*,DanhMucToaNhaService,BangGiaPhongRepository}.java`, `suachua/{QuanLyBaoGiaController,DanhSachThoController,YeuCauSuaChuaService}.java`, `nguoithue/{NguoiThueRepository,NguoiThueService,NhatKyThaoTacController}.java`, `hopdong/{HopDongService,NguoiOCungService}.java`, `billing/{TinhHoaDonRepository,TaoHoaDonHangLoatService}.java`, `nguoidung/QuanLyNguoiDungService.java`, 3 seeder
- `backend/src/test/**` (fixture + test mới)
- Không được sửa: frontend, `deploy/`, migration cũ.

## Test bắt buộc
- 7 test H đang có: đỏ ở bước 1, xanh ở bước 3.
- Test H3, H9 (phần unique SĐT theo tổ chức), H10–H13, H17, H18.
- `TachToChucIntegrationTest` (B→A và A→B, 4 vai), `DanhMucEndpointTest`, lượt cùng tổ chức.
- Test DB: gán `PHAN_QUYEN_TOA` chéo tổ chức → lỗi FK; `HOP_DONG` với người thuê khác tổ chức → lỗi trigger; `UPDATE NGUOI_DUNG SET to_chuc_id` → lỗi.
- Test migration trên dữ liệu demo.

## Nghiệm thu đo được
1. `./gradlew test` xanh; số test ≥ 743 + số test mới.
2. `TachToChucIntegrationTest` báo số request đã bắn ≥ 184 × 4 vai × 2 chiều, 0 phản hồi 2xx, 0 lần thấy `ORG_A_MARKER`.
3. `DanhMucEndpointTest` đỏ nếu thêm thử một `@GetMapping` mới không khai báo (chứng minh bằng một lần chạy thử rồi xoá).
4. Truy cập chéo trả 404, cùng tổ chức nhưng không có quyền toà vẫn 403 (test riêng).
5. Demo (`docker compose -f docker-compose.demo.yml up`) đăng nhập 5 vai mẫu, các màn chính mở được như trước.

## Rủi ro
- Lô lớn nhất; dễ quá một phiên → được dừng sau bước 2 hoặc 3, báo phần đã xong.
- Đổi `NguoiDung` record đụng nhiều chỗ: giữ constructor cũ để diff nhỏ.
- Backfill nhật ký phải tạm tắt trigger append-only; quên bật lại = mất bảo vệ → có test khẳng định UPDATE nhật ký vẫn bị chặn sau V65.

**Phụ thuộc:** không. **Song song:** không (mọi lô dựa trên S1).

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
