# S6 — Thương hiệu Ardo: tên, logo "Ô cửa sáng đèn", favicon, màu

**Mục tiêu:** người dùng không còn thấy chữ "MiniApart" ở bất kỳ màn, PDF, thư, thông báo nào; app, trang công khai, tab trình duyệt và thư dùng logo Ardo đã duyệt; tên kỹ thuật giữ nguyên.

**Đọc trước:** spec §0 (C6, C8), §13, §14 (mẫu hợp đồng); rà soát §6 (nhắc tiền); [docs/brand/ardo/README.md](../../brand/ardo/README.md) (hướng đã duyệt, bảng màu, quy tắc dùng: vùng an toàn, cỡ nhỏ nhất, chọn bản sáng/tối, Đồng không dùng cho chữ/nút trên nền sáng); plan §2.

**Worktree/nhánh** (sau khi S1 đã gộp): `git worktree add ../Ardo-s6 -b saas/s6-thuong-hieu saas/spec && cd ../Ardo-s6/frontend && npm ci`.

## Việc
1. Liệt kê: `grep -rn "MiniApart" frontend/src frontend/index.html backend/src/main` (đầu bản 1 đếm được 32 chỗ; đếm lại, ghi số). Đổi chữ hiển thị thành "Ardo": `index.html` (`<title>`, meta), `design/shell/NavPanel.tsx`, `design/shell/TopBar.tsx`, `design/core/*`, `congKhai/*`, `HopDongThaoTac.tsx`, `ThoChiPhi.tsx`, `HopDongPdfService.java`, `MauHopDongChuan.java` (chỉ ảnh hưởng hợp đồng tạo mới; hồ sơ đã chốt giữ snapshot).
2. **Giữ nguyên** (tên kỹ thuật): package `com.prj1.ccm`, `MiniApartApplication`, `miniapart.local`, `miniapart_app`, `miniapart-tokens`, `/var/lib/miniapart/...`, file migration cũ (V53, V58), `spring.application.name`. Ghi danh sách giữ lại vào báo cáo.
3. Logo: chép (không sửa) từ `docs/brand/ardo/` vào `frontend/public/brand/`: `svg/ardo-logo-ngang.svg`, `svg/ardo-trang.svg`, `svg/ardo-bieu-tuong.svg`, `svg/favicon.svg`, `png/favicon-16.png`, `png/favicon-32.png`, `png/apple-touch-icon-180.png`, `png/ardo-icon-192.png`, `png/ardo-icon-512.png`. `index.html`: `<link rel="icon">` SVG + PNG 32, `apple-touch-icon`. Khung app (`NavPanel`/`TopBar`): thay glyph/chữ thương hiệu bằng `<img src="/brand/ardo-logo-ngang.svg" alt="Ardo">` cao ≥ 20 px (nền tối dùng `ardo-trang.svg`); ở cỡ < 48 px dùng `favicon.svg`. Không vẽ lại chữ "Ardo" bằng font.
4. Màu: thêm token `--dong: #B98D4F` cạnh `--muc` có sẵn (`--muc` đang khai ở `frontend/src/tokens/overlay-ui-redesign.css` và `frontend/src/congKhai/congKhai.css`, lần kiểm 28/11), chỉ dùng cho điểm nhấn; không đổi màu chữ/nút sẵn có.
5. Nội dung nhắc tiền và thông báo (`thongbao/NhacTienService` và mẫu thông báo): mang tên toà/tổ chức của chính hoá đơn, không mang tên sản phẩm cứng.
6. Test snapshot/chuỗi đang khẳng định "MiniApart" cập nhật theo.

## File được sửa
Các file ra từ lệnh grep ở bước 1 trừ danh sách giữ; `frontend/index.html`; `frontend/public/brand/*` (mới, chép nguyên); `design/shell/{NavPanel,TopBar}.tsx`; `frontend/src/tokens/overlay-ui-redesign.css`, `frontend/src/congKhai/congKhai.css` (chỉ thêm `--dong`); `docs/saas/evidence/s6/` (ảnh); `thongbao/NhacTien*`; test tương ứng. Không sửa `docs/brand/`.

## Test bắt buộc
- Test hiện có cập nhật chuỗi, xanh.
- Một test PDF: hợp đồng tạo mới không chứa "MiniApart".
- Vitest: khung app render `<img alt="Ardo">` trỏ `/brand/ardo-logo-ngang.svg`.

## Nghiệm thu đo được
1. `grep -rn "MiniApart" frontend/src frontend/index.html backend/src/main/java/com/prj1/ccm --include=*.tsx --include=*.ts --include=*.html --include=*.java | grep -v "MiniApartApplication\|miniapart"` → 0 dòng.
2. `diff -r docs/brand/ardo/svg/favicon.svg frontend/public/brand/favicon.svg` (và các file đã chép) → không khác.
3. Lệnh backend và frontend ở plan §2 quy tắc 5 xanh.
4. Local (`FRONTEND_PORT=5186 docker compose -p ardo-s6 up -d --build`): ảnh khung app 1440 px và trang `/tim-phong` 390 px, lưu `docs/saas/evidence/s6/`; tab trình duyệt hiện favicon Ardo.

## Rủi ro
- Đụng chuỗi trong file S5 cũng sửa (`congKhai/*`): gộp sau S5.
- `TopBar.tsx` S4 cũng sửa (bộ chuyển tổ chức): S6 gộp trước khi S4 tách nhánh.

**Phụ thuộc:** S1. **Song song:** S2, S3, S5 (gộp sau S5, trước S4). Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả + đường dẫn ảnh · việc chưa làm và lý do.
