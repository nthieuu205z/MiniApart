# S6 — Đổi tên hiển thị MiniApart → Ardo

**Mục tiêu:** người dùng không còn thấy chữ "MiniApart" ở bất kỳ màn, PDF, thư, thông báo nào; tên kỹ thuật giữ nguyên.

**Đọc trước:** spec §0 (C6), §13, §14 (mẫu hợp đồng); rà soát §6 (nhắc tiền).

## Việc
1. Liệt kê: `grep -rn "MiniApart" frontend/src frontend/index.html backend/src/main` (đầu lô có 32 chỗ). Đổi chữ hiển thị thành "Ardo": `index.html` (`<title>`, meta), `design/shell/NavPanel.tsx`, `design/core/*`, `congKhai/*`, `HopDongThaoTac.tsx`, `ThoChiPhi.tsx`, `HopDongPdfService.java`, `MauHopDongChuan.java` (chỉ ảnh hưởng hợp đồng tạo mới; hồ sơ đã chốt giữ snapshot).
2. **Giữ nguyên** (tên kỹ thuật): package `com.prj1.ccm`, `MiniApartApplication`, `miniapart.local`, `miniapart_app`, `miniapart-tokens`, `/var/lib/miniapart/...`, file migration cũ (V53, V58), `spring.application.name`. Ghi danh sách giữ lại vào báo cáo.
3. Nội dung nhắc tiền và thông báo (`thongbao/NhacTienService` và mẫu thông báo): mang tên toà/tổ chức của chính hoá đơn, không mang tên sản phẩm cứng.
4. Logo: dùng chỗ hiện có (`Glyph`/`NavPanel`), chưa thay ảnh (nhóm khác làm); chỉ đổi chữ.
5. Test snapshot/chuỗi đang khẳng định "MiniApart" cập nhật theo.

## File được sửa
Đúng các file ra từ lệnh grep ở bước 1 trừ danh sách giữ, cộng `thongbao/NhacTien*`, test tương ứng.

## Test bắt buộc
- Test hiện có cập nhật chuỗi, xanh.
- Một test PDF: hợp đồng tạo mới không chứa "MiniApart".

## Nghiệm thu đo được
1. `grep -rn "MiniApart" frontend/src frontend/index.html backend/src/main/java/com/prj1/ccm --include=*.tsx --include=*.ts --include=*.html --include=*.java | grep -v "MiniApartApplication\|miniapart"` → 0 dòng.
2. `./gradlew test`, `npm test && npm run build` xanh.

## Rủi ro
- Đụng chuỗi trong file S5 cũng sửa (`congKhai/*`): gộp sau S5.

**Phụ thuộc:** S1. **Song song:** S2–S5 (gộp sau S5).

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
