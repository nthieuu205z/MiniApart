# S9 — Chỗ cắm landing Ardo ở `/`

**Mục tiêu:** `/` hiện trang bán Ardo tối thiểu có CTA đúng chỗ, để Fable thay nội dung sau mà không phải đụng định tuyến.

**Đọc trước:** spec §9 (giao diện), §14; `docs/design/ui-redesign/landing/README.md`; `congKhai/tuyen.ts`, `App.tsx:240-310`.

## Việc
1. `frontend/src/congKhai/TrangBanArdo.tsx`: component không prop, xuất mặc định. Nội dung tạm: tên Ardo, một câu mô tả, nút "Dùng thử miễn phí" → `/dang-ky`, nút "Tìm phòng" → `/tim-phong`, link "Đăng nhập" → `/dang-nhap`. Dùng `CongKhaiKhung` và token thiết kế có sẵn, không thêm thư viện.
2. `tuyen.ts`: `/` → `{loai:'trang-ban'}`; `TrangChu.tsx` thôi gắn `/` (giữ file, Fable quyết bỏ hay gộp).
3. Comment đầu file: `// Fable thay nội dung file này; giữ: export default, không prop, 3 CTA và đích của chúng.`
4. `dinhTuyen.ts:113`: người đã đăng nhập vào `/` vẫn đi thẳng trang đầu theo vai (giữ hành vi cũ).

## File được sửa
`frontend/src/congKhai/TrangBanArdo.tsx` (mới), `frontend/src/congKhai/tuyen.ts`, `frontend/src/App.tsx`, `frontend/src/dinhTuyen.ts` (nếu cần), test.

## Test bắt buộc
- `/` chưa đăng nhập render `TrangBanArdo`, 3 CTA đúng `href`.
- `/` đã đăng nhập → trang đầu theo vai.
- `dinhTuyen.test.ts` cũ xanh.

## Nghiệm thu đo được
1. `npm test && npm run build` xanh.
2. Ảnh chụp `/` ở 1440 px và 390 px.

## Rủi ro
- Không có. Nội dung thật chờ Fable.

**Phụ thuộc:** S4 (tuyến `/dang-ky`). **Song song:** S5, S6, S8.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
