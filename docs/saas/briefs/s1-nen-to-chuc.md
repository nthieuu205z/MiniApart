# S1 — Nền tổ chức + tài khoản toàn cục + thành viên + lớp chặn + vá lỗ + test quét

**Mục tiêu:** sau lô này, dữ liệu hiện có thuộc tổ chức "Demo"; mỗi người là một `TAI_KHOAN` toàn cục, vào tổ chức qua một hàng `NGUOI_DUNG` (từ giờ nghĩa là **thành viên**); token mang thành viên đang chọn; và **không endpoint nào** cho thành viên của tổ chức B đọc/sửa dữ liệu của A, kể cả khi cùng một tài khoản là thành viên cả A lẫn B. Có test tự động chứng minh.

**Đọc trước:** spec §0 (C2, E1, E3, E5, E9), §1 (toàn bộ, trừ `MA_DUNG_MOT_LAN`/`MA_THAM_GIA`), §2 (JWT, interceptor, đăng nhập bước 1–5), §5, §13; rà soát §3–§7; plan §2 (quy tắc chung, lệnh test).

**Worktree/nhánh:** `cd /Users/nthieuu/Documents/PRJ/Ardo-spec && git worktree add ../Ardo-s1 -b saas/s1-nen-to-chuc saas/spec`.

## Bước (mỗi bước xanh mới sang bước sau)

1. **Test đỏ cho lỗ đang có** (trước khi sửa gì): một test cho mỗi mã H1, H2, H4, H5, H6, H7, H8, tên test bắt đầu bằng mã (`h1_nguoiThueKhongDocDuocBaoGia…`). Chạy thấy đỏ, ghi lại tên + lỗi.
2. **Migration `V65__to_chuc_tai_khoan.sql`** đúng spec §1.1 (`TO_CHUC` + seed Demo id=1, `TAI_KHOAN` + 2 unique index), §1.4 (cột, unique, FK kép, trigger liên kết chéo, trigger cấm đổi `to_chuc_id`/`tai_khoan_id` của `NGUOI_DUNG`) và §1.5 (kiểm SĐT không trùng → `RAISE`; chép `NGUOI_DUNG` → `TAI_KHOAN` cùng id; `setval`; backfill `to_chuc_id = 1`, QTHT NULL; `TOA_NHA.dang_cong_khai = TRUE`; bỏ 4 cột đã chép). Chưa tạo `MA_DUNG_MOT_LAN` (S2), `MA_THAM_GIA` (S3).
   - `NHAT_KY_THAO_TAC`: `ALTER TABLE … DISABLE TRIGGER trg_nhat_ky_bat_bien` → backfill → `ENABLE`; mở rộng `gan_toa_nha_nhat_ky()` điền `to_chuc_id`.
   - Sửa mọi INSERT vào `TOA_NHA`, `NGUOI_DUNG`, `NGUOI_THUE`: repository, `PresentationDemoSeeder` (seeder duy nhất ghi thẳng `NGUOI_DUNG`, lần kiểm 28/11), `DemoDataSeeder`, `ThoBatchDemoSeeder`, và fixture test (19 câu `INSERT INTO NGUOI_DUNG` trong 10 file: `grep -rln "INTO NGUOI_DUNG" backend/src/test`). Fixture tạo `TAI_KHOAN` trước rồi `NGUOI_DUNG` qua một helper dùng chung `support/TaiKhoanThu.java` (`tao(jdbc, vaiTro, toChucId)` trả id thành viên). `PHAN_QUYEN_TOA` (60 INSERT) tự điền `to_chuc_id` bằng trigger, không sửa.
3. **Lớp chặn + phiên** (spec §2, §5.1–5.3):
   - `NguoiDung` + `NguoiDungDangNhap` thêm `taiKhoanId`, `toChucId`; **giữ constructor đúng chữ ký cũ** cho 25 file đang gọi `new NguoiDung(`. Record mới `auth/TaiKhoan`.
   - `auth/NguoiDungRepository.java` (nơi duy nhất đọc/ghi `mat_khau_hash`, `phien_ban_token`, `so_lan_sai`, `khoa_den`, lần kiểm 28/11): mật khẩu + khoá đọc/ghi ở `TAI_KHOAN`, `phien_ban_token` thành viên ở `NGUOI_DUNG`; các hàm tạo người dùng đang có (dùng bởi `QuanLyNguoiDungService`, `NguoiOCungService.kichHoatTaiKhoan`, `KichHoatTaiKhoanService`) tạo `TAI_KHOAN` (email NULL, SĐT) + thành viên trong tổ chức của người gọi, để các luồng đó còn chạy tới khi S2/S3 gỡ.
   - `JwtTokenService.createToken` ghi claim `tk`, `tkv`, `nd`, `ndv`, `to_chuc_id`, `vai`; `TokenClaims` thêm trường. Ở S1 token luôn có `nd`.
   - `AuthInterceptor`: đọc tài khoản + thành viên + tổ chức theo spec §2; lệch claim → 401; tổ chức `BI_KHOA` → 403 `TO_CHUC_BI_KHOA`; attribute mới `CURRENT_ACCOUNT_ATTRIBUTE`; MDC `taiKhoan`/`toChuc`/`nguoiDung`.
   - `XacThucService` (đăng nhập): tìm `TAI_KHOAN` theo SĐT trong tài khoản cũ (email NULL), kiểm mật khẩu, chọn thành viên theo spec §2 bước 4 (dữ liệu cũ mỗi tài khoản đúng 1 thành viên), trả token. Nhánh email, token không thành viên, chuyển tổ chức là việc của S2.
   - `PhanQuyenToaService`: `kiemTraToaThuocToChuc` (private, 404) gọi đầu `layToaNhaNeuNguoiDungDuocXem`; `kiemTraCungToChuc` (public, 404). `ToaNha`/`ToaNhaRepository` đọc `to_chuc_id`.
   - `DanhMucToaNhaService.tao`: gán `to_chuc_id` của người tạo; báo trùng mã toà chỉ trong tổ chức.
   - Vá: H1, H2 (`QuanLyBaoGiaController` gọi kiểm như `ThoDashboardService.layChungTu:632`), H3 (`DanhSachThoController` lọc `to_chuc_id` của thành viên), H4 (`NguoiThueRepository` :137, :190 thay `NOT EXISTS` bằng `to_chuc_id = ?`), H5/H6 (`kiemTraCungToChuc` trước khi gắn người thuê), H7 (`BangGiaPhongRepository.java:72` thêm `AND phong_id = ?`, 0 dòng → 404), H8 (lọc tổ chức), H10 (`YeuCauSuaChuaService:234` thợ phải là thành viên cùng tổ chức), H11–H13 (bỏ nhánh QTHT đọc nghiệp vụ; `/api/nguoi-dung` của QTHT trả 403 tới khi S3 gỡ), H17 (`TinhHoaDonRepository:303`, `TaoHoaDonHangLoatService:222` lọc tổ chức), H18 (hết nhờ `NGUOI_THUE` có tổ chức; thêm test).
   - Tạo hồ sơ người thuê (`NguoiThueService`) gán `to_chuc_id` của người tạo.
4. **Test quét** spec §5.4: `support/HaiToChucFixture.java` (2 tổ chức + 8 danh tính; M1–M4 là tài khoản hai nơi đang chọn B; dữ liệu A gắn cho thành viên A của M1–M4), `TachToChucIntegrationTest`, `DanhMucEndpointTest`; và test migration: V1→V64 + seeder demo, rồi V65, khẳng định số hàng mọi bảng không đổi, mọi hàng gốc có `to_chuc_id = 1`, `count(TAI_KHOAN) = count(NGUOI_DUNG)` và `NGUOI_DUNG.tai_khoan_id = NGUOI_DUNG.id`.

## File được sửa
- `backend/src/main/resources/db/migration/V65__to_chuc_tai_khoan.sql` (mới)
- `backend/src/main/java/com/prj1/ccm/`: `nguoidung/NguoiDung.java`, `auth/{TaiKhoan (mới),NguoiDungDangNhap,NguoiDungRepository,AuthInterceptor,JwtTokenService,XacThucService,ThongTinNguoiDung}.java`, `toanha/{PhanQuyenToaService,ToaNha*,DanhMucToaNhaService,BangGiaPhongRepository}.java`, `suachua/{QuanLyBaoGiaController,DanhSachThoController,YeuCauSuaChuaService}.java`, `nguoithue/{NguoiThueRepository,NguoiThueService,NhatKyThaoTacController}.java`, `hopdong/{HopDongService,NguoiOCungService,NguoiOCungRepository}.java`, `billing/{TinhHoaDonRepository,TaoHoaDonHangLoatService}.java`, `nguoidung/QuanLyNguoiDungService.java`, `thongbao/{ThongBaoRepository,NhacTienRepository}.java` (chỉ nếu đọc cột đã dời), 3 seeder. Tìm chỗ đọc cột đã dời: `grep -rn "mat_khau_hash\|so_lan_sai\|khoa_den\|lan_sai_dau_tien" backend/src/main`.
- `backend/src/test/**` (fixture + test mới)
- Không được sửa: frontend, `deploy/`, migration cũ.

## Test bắt buộc
- 7 test H đang có: đỏ ở bước 1, xanh ở bước 3.
- Test H3, H9 (SĐT không còn unique ở thành viên; hai tài khoản mới cùng SĐT liên hệ được), H10–H13, H17, H18.
- `TachToChucIntegrationTest` (B→A và A→B, 8 danh tính), `DanhMucEndpointTest`, lượt cùng tổ chức.
- Test DB: gán `PHAN_QUYEN_TOA` chéo tổ chức → lỗi FK; `HOP_DONG` với người thuê khác tổ chức → lỗi trigger; `UPDATE NGUOI_DUNG SET to_chuc_id` / `SET tai_khoan_id` → lỗi; hai thành viên cùng tài khoản trong một tổ chức → lỗi unique; `UPDATE NHAT_KY_THAO_TAC` vẫn bị chặn sau V65.
- Token: claim `nd` là thành viên của tài khoản khác → 401; tổ chức `BI_KHOA` → 403 `TO_CHUC_BI_KHOA`.
- Đăng nhập SĐT của 5 tài khoản mẫu V2 vẫn ra token đúng vai.
- Test migration trên dữ liệu demo.

## Nghiệm thu đo được
1. Lệnh backend ở plan §2 quy tắc 5 xanh; số `@Test` cuối ≥ số đầu lô + số test mới (ghi cả hai số).
2. `TachToChucIntegrationTest` in số request đã bắn ≥ số handler × 8 danh tính × 2 chiều; 0 phản hồi 2xx trên id của tổ chức kia; 0 lần thấy marker của tổ chức kia.
3. `DanhMucEndpointTest` đỏ khi thêm thử một `@GetMapping` không khai báo (chạy một lần rồi xoá, dán dòng lỗi).
4. Truy cập chéo trả 404, cùng tổ chức nhưng không có quyền toà vẫn 403 (test riêng).
5. Demo: `lsof -iTCP:5190 -sTCP:LISTEN` trống (có stack khác thì báo, không dừng stack của người khác) → `docker compose -p ardo-s1-demo -f docker-compose.demo.yml up -d --build` → `http://127.0.0.1:5190`: đăng nhập 5 vai mẫu bằng SĐT, các màn chính mở được như trước; xong `docker compose -p ardo-s1-demo -f docker-compose.demo.yml down` (không `-v`).

## Rủi ro
- Lô lớn nhất; được dừng sau bước 2 hoặc 3, báo phần đã xong.
- Đổi `NguoiDung` record đụng nhiều chỗ: giữ constructor cũ để diff nhỏ.
- Backfill nhật ký phải tạm tắt trigger append-only; quên bật lại = mất bảo vệ → có test khẳng định.
- Truy vấn đọc `NGUOI_DUNG.so_dien_thoai` để **đăng nhập** chuyển sang `TAI_KHOAN`; truy vấn chỉ hiển thị giữ nguyên.

**Phụ thuộc:** không. **Song song:** không (mọi lô dựa trên S1). Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do.
