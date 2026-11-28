# S5 — Cổng công khai: cờ đăng phòng, ảnh phòng, gom `/tim-phong`

**Mục tiêu:** `/tim-phong` gom phòng trống của các tổ chức đã bật đăng; mỗi tổ chức tự nhập mô tả, tiện ích, ảnh; khách vô danh không ghi được DB ngoài đặt lịch hẹn.

**Đọc trước:** spec §9, §11 (tải ảnh, spam); rà soát H14, H15; plan §2. Code S1 đã gộp: `TOA_NHA.dang_cong_khai`, `TO_CHUC.trang_thai`, `PhanQuyenToaService`, `support/HaiToChucFixture.java`.

**Worktree/nhánh** (sau khi S1 đã gộp): `git worktree add ../Ardo-s5 -b saas/s5-cong-cong-khai saas/spec && cd ../Ardo-s5/frontend && npm ci`.

## Việc (backend)
1. `V68__anh_phong.sql`: `ANH_DINH_KEM.doi_tuong_loai` thêm `'PHONG'`, cột `thu_tu` (cột `dang_cong_khai` đã có từ S1).
2. `PublicPortalRepository` (:25, :49) lọc `t.dang_cong_khai AND tc.trang_thai='HOAT_DONG'`; trả thêm tên toà, ảnh đầu tiên.
3. Bỏ `dongBoTheoToaNhaId` khỏi các GET công khai (`PublicPortalService.java:127-134`), thay bằng `@Scheduled` mỗi giờ cho toà đang đăng (comment `shortcut:` như spec §9).
4. Endpoint quản lý: `PUT /api/toa-nha/{id}/dang-cong-khai`, `PUT /api/phong/{id}/thong-tin-cong-khai`, `POST/DELETE /api/phong/{id}/anh…`, `PUT /api/phong/{id}/anh/thu-tu` — qua `layToaNhaNeuNhanVienDuocXem`. Ảnh: tái dùng kiểm định dạng của `AnhDinhKemService.java:198`, ghi lại bằng `ImageIO` (bỏ metadata), cạnh dài ≤ 1600 px, ≤ 8 ảnh/phòng.
5. `GET /api/public/anh/{id}`: chỉ ảnh `PHONG` của toà đang đăng, `Cache-Control: public, max-age=86400`.
6. `dat-lich-hen`: chỉ toà đang đăng; đăng ký nhóm rate limit 10/giờ/IP vào filter của S2 (S2 chưa gộp thì bỏ bước này, ghi trong báo cáo; điều phối thêm sau khi gộp).

## Việc (frontend)
7. Hồ sơ toà: công tắc "Đăng phòng trống lên Ardo". Hồ sơ phòng: tab "Đăng phòng" (mô tả ≤ 2000, tiện ích dạng thẻ, ảnh: tải lên, xoá, kéo đổi thứ tự). Nút chính màu Mực; Đồng chỉ làm điểm nhấn (spec C8).
8. `TimPhong.tsx`, `ChiTietPhong.tsx`: hiện tên toà, ảnh từ `/api/public/anh/{id}`; trống thì hiện "Chưa có phòng nào đang đăng".

## File được sửa
Backend: `publicportal/**`, `nguoithue/AnhDinhKemService.java` (tách hàm kiểm ảnh dùng chung, không đổi hành vi cũ), `toanha/` (controller/service đăng phòng), `config/RateLimit*.java` (chỉ đăng ký nhóm), migration V68, test + bảng mẫu `TachToChucIntegrationTest`/`DanhMucEndpointTest`. Frontend: `congKhai/TimPhong.tsx`, `congKhai/ChiTietPhong.tsx`, màn hồ sơ toà/phòng hiện có (`HoSoToa360.tsx`, `HoSoPhong360.tsx`), test.

## Test bắt buộc
- Toà tắt đăng → không xuất hiện ở `/api/public/*`, `GET /api/public/anh/{id}` → 404, `dat-lich-hen` → 404.
- Tổ chức bị khoá → toà biến mất khỏi công khai.
- GET công khai không ghi DB (đếm `pg_stat_user_tables.n_tup_upd` trước/sau, hoặc spy repository).
- Ảnh có EXIF GPS → ảnh đọc ra không còn EXIF; tệp không phải ảnh → 400; ảnh thứ 9 → 409.
- Thành viên tổ chức B (kể cả tài khoản hai nơi đang chọn B) bật đăng toà của A → 404 (thêm vào bảng mẫu `TachToChucIntegrationTest`).
- Ảnh hồ sơ người thuê không lấy được qua `/api/public/anh/{id}`.
- Vitest: công tắc gọi đúng endpoint; danh sách trống hiện câu trống; tab Đăng phòng gửi đúng payload.

## Nghiệm thu đo được
1. Lệnh backend và frontend ở plan §2 quy tắc 5 xanh; ghi số test trước → sau.
2. Local (`FRONTEND_PORT=5185 docker compose -p ardo-s5 up -d --build`): 2 tổ chức, A bật đăng, B tắt → `curl -s http://127.0.0.1:5185/api/public/phong` chỉ có phòng của A (dán kết quả rút gọn).
3. `exiftool` (hoặc `ImageIO` metadata dump trong test) trên ảnh tải về: không có thẻ GPS.

## Rủi ro
- Demo đang có trang công khai: S1 đã đặt `dang_cong_khai = TRUE` cho dữ liệu cũ → demo không đổi.

**Phụ thuộc:** S1 (S2 cho filter rate limit). **Song song:** S2, S3, S6 (S6 gộp sau S5). Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do.
