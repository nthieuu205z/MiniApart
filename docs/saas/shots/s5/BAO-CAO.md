# Báo cáo lô S5 — cổng công khai

Nhánh `saas/s5-cong-cong-khai` (từ saas/spec @a162d7b). Không push, không merge.

## Test trước → sau
- Backend (docker, full suite): 791 xanh, 7 skip → **796 xanh, 0 lỗi, 7 skip** (+4 `CongKhaiPhongIntegrationTest`, +1 `PublicPortalServiceTest`).
- Frontend: `tsc -b` sạch · vitest 733 → **737 xanh** (+2 `DangPhong.test.tsx`, +2 `App.congKhai.test.tsx`) · `npm run build` xanh.

## Nghiệm thu
1. Lệnh backend/frontend ở trên xanh.
2. Local `ardo-s5` (cổng 5185): tổ chức A (toà đang đăng, 3 phòng) + tổ chức B (toà tắt, phòng B101). `GET /api/public/phong` chỉ trả A101, A102, A201; `GET /api/public/phong/{B101}` = 404; `POST /api/public/dat-lich-hen` vào toà B = 404.
3. Ảnh tải lên có GPS (exiftool trước: 2400x1800, GPSLatitude 21°1'42.6"N, Make TestCam) → tải về từ `/api/public/anh/{id}`: 1600x1200, **0 thẻ GPS**, `Cache-Control: public, max-age=86400`. Test tự động kiểm cùng điều này (đoạn APP1 chứa chuỗi GPS bị loại).

## Đã làm
- V68: `ANH_DINH_KEM.doi_tuong_loai` thêm `PHONG`, cột `thu_tu`.
- Công khai: lọc `dang_cong_khai AND tổ chức HOAT_DONG` (toà, phòng, chi tiết, đặt lịch); phòng trả thêm `dsAnh`, `anhDaiDien` = ảnh đầu; GET không còn gọi `dongBoTheoToaNhaId`, thay bằng `@Scheduled` mỗi giờ (comment `shortcut:`); `GET /api/public/anh/{id}` chỉ ảnh PHONG của toà đang đăng; `dat-lich-hen` toà tắt = 404.
- Quản lý (qua `layToaNhaNeuNhanVienDuocXem`): GET/PUT `/api/toa-nha/{id}/dang-cong-khai`; GET/PUT `/api/phong/{id}/thong-tin-cong-khai` (mô tả ≤ 2000, ≤ 20 tiện ích); POST/GET/DELETE `/api/phong/{id}/anh…`; PUT `…/anh/thu-tu`. Ảnh: dùng lại kiểm định dạng cũ, vẽ lại bằng ImageIO (bỏ metadata), cạnh dài ≤ 1600, ≤ 8 ảnh (thứ 9 → 409, khoá dòng phòng).
- Seeder demo (`DemoDataSeeder`, `PresentationDemoSeeder`) đặt `dang_cong_khai = TRUE` cho toà demo mới tạo (V65 chỉ phủ dữ liệu có sẵn lúc migrate).
- Test: toà tắt/khoá tổ chức/GET không ghi DB (spy `TrangThaiPhongService` + băm bảng)/EXIF/400/409/ảnh người thuê 404/B không bật được toà A (CHU, QL, M1, M4 đang chọn B → 404); `endpoints.txt` thêm 9 dòng. `AuthAndAppointmentWorkflowIntegrationTest` sửa theo hành vi mới (đồng bộ nay do job).
- Frontend: `DangPhong.tsx` (công tắc ở hồ sơ toà; khối "Đăng phòng" ở hồ sơ phòng: mô tả, thẻ tiện ích, tải/xoá/kéo đổi thứ tự ảnh + nút ◀ ▶); tìm phòng + chi tiết sang hệ Ardo (logo SVG, tên, nền chân trang Mực, tiêu đề cột Đồng, Be Vietnam Pro, không chữ nghiêng); câu "Chưa có phòng nào đang đăng"; chi tiết có dải ảnh; toà chưa có ảnh hiện "Chưa có ảnh" (không mượn ảnh toà khác).

## Ảnh (docs/saas/shots/s5/)
tim-phong-desktop, tim-phong-mobile, tim-phong-chua-co-phong, chi-tiet-phong-desktop, chi-tiet-phong-mobile, quan-ly-dang-phong, quan-ly-cong-tac-dang-toa.

## Chưa làm / lưu ý
- Rate limit 10/giờ/IP cho `dat-lich-hen`: S2 chưa gộp, không có `RateLimit*.java` → bỏ, điều phối thêm sau khi gộp S2.
- Ảnh phòng: không áp EXIF orientation (ảnh chụp dọc từ điện thoại có thể bị xoay); xoá tệp ngay khi xoá dòng (shortcut ghi trong code).
- Mô tả/tiện ích/ảnh ở khối thu gọn trong hồ sơ phòng (không phải tab thật, hồ sơ phòng chưa có hệ tab).
- Shell công khai (CongKhaiKhung, CSS) đã đổi tên/logo/màu tối thiểu; `TrangChu.tsx` chưa động tới (S6). Dễ xung đột nhỏ với S6 ở `CongKhaiKhung.tsx`, `congKhai.css`.
- Kéo thả ảnh chỉ kiểm bằng nút ◀ ▶ trong vitest (HTML5 drag chưa chạy tay trong trình duyệt).
