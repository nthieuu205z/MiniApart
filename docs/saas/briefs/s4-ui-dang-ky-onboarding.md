# S4 — UI đăng ký, xác thực, nhận tài khoản, quên mật khẩu, chọn tổ chức, onboarding

**Mục tiêu:** người dùng đi hết các luồng spec §3 trên giao diện, không còn màn SMS.

**Đọc trước:** spec §2, §3, §12; skill/thiết kế hiện có trong `frontend/src/design/`; màn đăng nhập hiện tại trong `App.tsx` và `TaiKhoanTruyCap.tsx`.

## Việc
1. Tuyến công khai mới trong `congKhai/tuyen.ts` + `App.tsx`: `/dang-ky`, `/xac-thuc-email`, `/nhan-tai-khoan`, `/quen-mat-khau`, `/dat-lai-mat-khau`. Đọc `ma` từ `location.hash`, xoá hash khỏi thanh địa chỉ ngay sau khi đọc (`history.replaceState`).
2. Màn đăng ký: tên tổ chức, họ tên, email, mật khẩu (hiện/ẩn), SĐT tuỳ chọn; sau gửi → màn "Kiểm tra email" (không tiết lộ email đã có hay chưa).
3. Đăng nhập: ô "Email hoặc số điện thoại"; khi API trả `canChonToChuc` → danh sách chọn tổ chức rồi gửi lại.
4. Nhận tài khoản: hiện tên tổ chức + vai từ `loi-moi/xem`, đặt mật khẩu 2 lần, vào thẳng app.
5. Onboarding sau xác thực email (CHU, tổ chức chưa có toà): một màn 3 bước — tạo toà đầu tiên → thêm phòng (dùng màn tạo phòng hàng loạt có sẵn) → mời quản lý (link sang `/nhan-su`, bỏ qua được). Dải "Dùng thử còn N ngày" trên đầu app cho CHU.
6. Xử lý lỗi chung: 429 → "Thử lại sau N phút"; 403 `TO_CHUC_BI_KHOA` → màn thông báo tổ chức tạm khoá, xoá phiên.
7. Xoá màn kích hoạt bằng mã SMS trong `TaiKhoanTruyCap.tsx` (giữ phần trợ giúp nếu còn dùng).

## File được sửa
`frontend/src/congKhai/tuyen.ts`, `frontend/src/App.tsx`, `frontend/src/authSession.ts`, `frontend/src/TaiKhoanTruyCap.tsx`, `frontend/src/dinhTuyen.ts`, file mới `frontend/src/taiKhoan/*.tsx`, test `*.test.tsx`. Không đụng backend.

## Test bắt buộc (vitest)
- Mỗi màn: gửi đúng payload; hiển thị đúng kết quả 202/400/429.
- `ma` trong hash bị xoá khỏi URL sau khi đọc.
- Đăng nhập nhiều tổ chức: chọn → gửi lại kèm `toChucId`.
- Màn "Kiểm tra email" giống hệt cho email mới và email đã có.
- `App.dangNhap.test.tsx` cũ cập nhật theo nhãn mới, vẫn xanh.

## Nghiệm thu đo được
1. `npm test && npm run build` xanh.
2. Chạy local (backend S2, `ARDO_EMAIL_PROVIDER=log`): quay màn hình hoặc chụp 6 ảnh: đăng ký → kiểm tra email → mở link từ log → onboarding bước 1 → đăng xuất → quên mật khẩu → đặt lại → đăng nhập. Đính kèm đường dẫn ảnh.
3. Ở 390 px chiều ngang mọi màn không cuộn ngang.

## Rủi ro
- Lệch hợp đồng API với S2: chỉ dùng đúng payload ghi ở spec §3; lệch thì báo, không tự đoán.

**Phụ thuộc:** S2. **Song song:** S3, S5, S6.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
