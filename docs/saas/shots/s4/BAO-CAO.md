# BÁO CÁO S4 — UI tài khoản, Bắt đầu, nhập mã, bộ chuyển tổ chức

Nhánh `saas/s4-ui-tai-khoan` (từ `saas/spec` @1b735e4). Ảnh: `docs/saas/evidence/s4/`.

## Test
- Frontend: **80 file / 742 test → 81 file / 760 test**, `npx tsc -b && npx vitest run && npm run build` xanh. Không đụng backend.
- Mới: `src/taiKhoan/taiKhoan.test.tsx` (19 test: payload từng màn, 202/400/404/429, hash `ma` bị xoá, mã `/tham-gia` giữ qua đăng nhập, đăng ký không ô mật khẩu + màn "Kiểm tra email" giống hệt, `dangChon=null`→`/bat-dau`, xem trước mã/`CHO_DUYET`/404, bộ chuyển, 403 `CHUA_CHON_TO_CHUC`/`TO_CHUC_BI_KHOA`, `/` khách vs đã đăng nhập).
- Sửa test cũ theo dạng `login`/`me` mới (`src/phienMau.ts` là dữ liệu mẫu chung): `App.test`, `App.tho.test`, `App.congKhai.test`, `api.test`, `ThoCongViec.test`, `dungChung.test`; bỏ test "đặt lại mật khẩu bằng SĐT" ở `managementFlows.test` (màn đã xoá, thay bằng test mới).

## Đầu-cuối trên stack riêng
Stack `ardo-s4` (cổng 5184, `ARDO_EMAIL_PROVIDER=log`, seeder demo, DB `miniapart_demo_s4`), link thư lấy từ log `HopThuDev`. Đã chạy thật, đều đạt:
đăng ký email mới → xác thực + đặt mật khẩu → `/bat-dau` → tạo tổ chức → onboarding (tạo toà thật qua form) → tài khoản 2 mở link `/tham-gia#ma=…` khi chưa đăng nhập → sang đăng nhập → quay lại `/tham-gia` thấy tên tổ chức/vai → xác nhận → vào `/viec-cua-toi` → bộ chuyển có 2 tổ chức → chuyển → trang đầu tổ chức kia; quên mật khẩu → đặt lại → mật khẩu cũ bị từ chối, mới vào được; đăng nhập bằng SĐT `0999000011` (tài khoản demo cũ) → `/hom-nay`. Ở 390 px: `scrollWidth == innerWidth` cho `/`, đăng nhập, đăng ký, quên mật khẩu, `/bat-dau`, `/thiet-lap`, `/hom-nay` (bộ chuyển mở). Stack đã dọn (container, volume, image, thư mục scratch).

## Ảnh (1440 nếu không ghi 390)
01 trang bán `/` · 02 đăng ký · 03 "Kiểm tra email" · 04 đặt mật khẩu (email che, hiện/ẩn) · 05 Bắt đầu · 06 onboarding bước 1 (toà) · 07 bước 2 (phòng, màn hàng loạt có sẵn) · 08 trang đầu "Lan Home" · 09 `/tham-gia#ma` khi khách → ảnh đăng nhập sau chuyển hướng (hash đã xoá) · 10 xem trước mã · 11 trang đầu sau tham gia · 12 bộ chuyển mở (2 tổ chức) · 13 sau khi chuyển · 14 bộ chuyển ở 390 · 15 Bắt đầu 390 · 16 onboarding 390 · 17 `/` 390 · 18/19/20 đăng nhập/đăng ký/quên 390 · 21 đăng nhập · 22 quên mật khẩu · 23 đặt lại · 24 đăng nhập lại sau đặt lại · 25 SĐT demo cũ (một tổ chức → chỉ tên, không mũi tên).

## Lệch brief / quyết định (theo code thật)
- **`TrangBanArdo.tsx` = `TrangChu.tsx` đổi tên** (`git mv`): S6 đã đưa landing Ardo thật vào `TrangChu`, nên không viết bản tạm; giữ `onClick` (điều hướng SPA) và 3 CTA đúng đích. `layTuyenCongKhai('/')` → `trang-ban`.
- **Dạng phiên đổi hẳn**: `/api/auth/login` trả `{token, thoiHanGiay, dangChon}`, `/me` trả `{taiKhoan, dangChon}`. `api.ts`: `fetchPhien` (thô) + `fetchCurrentUser` (dạng phẳng cho màn cũ, ném 403 `CHUA_CHON_TO_CHUC` nếu chưa chọn tổ chức); `tenVaiTro` tự suy từ vai (backend không còn trả). Mọi lời gọi cấp token mới đi qua `vaoPhien` (lưu token → gọi `/me` → điều hướng).
- `dinhTuyen.ts` **không đổi** (đã chuyển `/`→trang đầu); chỉ `App.tsx`/`tuyen.ts` đổi. Người đã đăng nhập vào `/`, `/dang-nhap`, `/dang-ky`… bị chuyển đi (trước kia vẫn xem được landing) — test cũ sửa theo.
- Lời mời = `trangThai 'CHO_NHAN'` trong `GET /api/tai-khoan/to-chuc`. Lỗi chung (429/403) ở `taoLoiApi` (api.ts), dùng cho `api.ts`, `managementApi`, `financeApi`, `workerDashboardApi`. Tách `diaChi.ts` (`nap`) để test thay `location.assign`.
- Onboarding là trang riêng `/thiet-lap` (ngoài khung app) nhúng `FormToaNha` + `DanhMucPhong` có sẵn; tạo toà cần BIN/TK ngân hàng thật nên không thu gọn form. Bước 3 sang `/thanh-vien` (route của S8, chưa có ở nhánh này).
- Xoá `TaiKhoanTruyCap.tsx`, `CongCuDan.tsx` (màn SMS + cổng cũ); không còn lời gọi `/api/auth/kich-hoat`. CSS `.dn*` trong `congKhai.css` thành thừa (chưa xoá).
- Sửa lỗi nhìn thấy khi chụp: `.logo` toàn cục (`design/components.css`, ô vuông thương hiệu) đè logo chữ trên landing/đăng nhập → ghi đè trong `landing.css`; ô Tìm nhanh ở thanh trên co theo để bộ chuyển hiện được tên ở 390 px.

## Chưa làm / rủi ro
- Màn quản trị nền tảng (QTHT, `toChuc = null`) không có bộ chuyển; QTHT nhiều thành viên chưa xử lý.
- Người chỉ có một tổ chức không có mục "Nhập mã/Tạo tổ chức mới" trong app (đúng brief: chỉ tên); vào được qua link `/tham-gia` hoặc `/bat-dau`.
- `/thiet-lap` không tự chặn người không phải chủ (backend vẫn chặn endpoint).
- Chưa thử 429 thật trên stack (đã test bằng mock `Retry-After`).
- Chạm `App.tsx` nhiều (khối định tuyến + render): S8 gộp sau sẽ phải rebase tay đoạn này.
