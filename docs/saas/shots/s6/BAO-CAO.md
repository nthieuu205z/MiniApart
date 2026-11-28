# S6 — Thương hiệu Ardo: báo cáo

Nhánh `saas/s6-thuong-hieu` (từ `saas/spec` @a162d7b). Không push/merge.

## Đã làm
- **Chuỗi**: `grep MiniApart` trong `frontend/src`, `index.html`, `backend/src/main` đếm lại = 32 dòng (kể cả 2 dòng migration V53/V58 và `MiniApartApplication`); đổi hết chữ hiển thị/chú thích sang "Ardo". Còn lại 0 dòng theo lệnh nghiệm thu số 1.
- **Giữ nguyên (tên kỹ thuật)**: package `com.prj1.ccm`, `MiniApartApplication`, `miniapart.local`, `miniapart_app`, `miniapart-tokens`, `/var/lib/miniapart/...`, khoá localStorage `miniapart.auth.token`, comment migration V58 (cả `db/migration` và `migration_variants`), `spring.application.name`, tên project docker `miniapart-*`, các chuỗi trong test backend dùng làm dữ liệu mẫu.
- **Logo/favicon**: 9 file chép nguyên từ `docs/brand/ardo/` vào `frontend/public/brand/` (diff/cmp = không khác). `index.html`: title, meta description, icon SVG + PNG 32, apple-touch-icon. `NavPanel`: `<img alt="Ardo" src="/brand/ardo-logo-ngang.svg">` cao 24px; thu gọn dùng `favicon.svg` 36px. Header/footer trang công khai dùng ảnh logo (footer nền Mực dùng `ardo-trang.svg`).
- **Màu**: token `--dong: #B98D4F` thêm cạnh `--ma-brand-primary` (overlay-ui-redesign.css) và cạnh `--muc` (congKhai.css). Trang tìm phòng/chi tiết phòng: `--rung` (xanh rừng) → Mực `#14181d`; không có chữ nghiêng sẵn trong CSS công khai; chữ Be Vietnam Pro giữ nguyên.
- **Nhắc tiền**: nội dung thông báo mang tên toà của hoá đơn: "Hoá đơn HD… (Toà A) sẽ đến hạn…" (join `TOA_NHA.ten` trong `NhacTienRepository`).
- **Hợp đồng**: `HopDongPdfService` (toà mặc định "Toà nhà Ardo"), `MauHopDongChuan` (tên mẫu + 12 điều khoản) đổi sang Ardo; hồ sơ đã chốt giữ snapshot (không đụng DB).
- **Landing `/`**: `TrangChu.tsx` viết lại theo `docs/design/ardo-landing/prototype` (cùng nội dung, CSS chép sang `landing.css` bọc dưới `.ardo`, ảnh trong `public/landing/`). Có tương tác: menu điện thoại, chọn vai (tab, phím mũi tên), tính thử hoá đơn bậc thang (`hoaDonMau.ts`), hiện dần khi cuộn. Nút chính "Dùng thử miễn phí" (quyết định 28/11). Trang đón người thuê cũ bỏ; người tìm phòng vào `/tim-phong`. `/` không còn qua `CongKhaiKhung`.

## Test
- Frontend `npx tsc -b && npx vitest run && npm run build`: xanh, 79 file / 738 test (có 5 test mới: landing h1 + nút, tính lại hoá đơn, đã đăng nhập vào `/`, logo NavPanel, 3 test `hoaDonMau`).
- Backend: test mới `HopDongPdfServiceTest.xuatPdf_hopDongMoi_mauChuanVaToaMacDinh_khongConTenMiniApart` + `NhacTien*`, `MauHopDong*`, `HopDongPdfServiceTest` xanh (chạy riêng). Full suite: BUILD SUCCESSFUL, 0 fail: 792 test, 7 skip (trước: 791 + 7 skip).

## Nghiệm thu
1. grep MiniApart (lệnh brief) → 0 dòng.
2. `diff`/`cmp` các file brand → không khác.
3. Lệnh frontend xanh; backend như trên.
4. Stack riêng `ardo-s6` cổng 5186 (dùng bản sao compose demo để có dữ liệu; đã `down -v` và xoá file tạm): ảnh trong `docs/saas/evidence/s6/`: `landing-1440/390.png`, `tim-phong-1440/390.png`, `app-1440/390.png`. Tab hiện favicon: kiểm bằng `<link rel=icon>` có trong HTML phục vụ, chưa nhìn trực quan thanh tab (ảnh CDP không chụp được thanh tab).

## Chưa làm / lưu ý
- `/dang-ky`, `/bat-dau` chưa có trang (thuộc S5); nút "Dùng thử miễn phí" đang trỏ `/dang-ky` → SPA chưa có route nên sẽ tới `/dang-nhap`. Gộp sau S5.
- `TopBar.tsx` không có chỗ hiển thị thương hiệu → không sửa.
- Người đã đăng nhập vào `/` thấy landing với link "Đăng nhập" (trước đây có "Vào trang của tôi"); nút này vẫn có ở `/tim-phong`.
- Ảnh app 1440/390 dùng token JWT tự ký bằng secret của stack tạm (không gõ mật khẩu).
