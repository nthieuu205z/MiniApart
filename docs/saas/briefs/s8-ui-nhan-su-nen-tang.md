# S8 — UI màn Nhân sự, màn Nền tảng (QTHT), link người thuê

**Mục tiêu:** CHU mời/khoá/cấp lại link cho nhân sự trên giao diện; QL/CHU tạo link nhận tài khoản cho người thuê; QTHT có màn Nền tảng thay màn Tài khoản.

**Đọc trước:** spec §5, §6, §7; API thật của S3 (đọc controller); `QuanLyTaiKhoan.tsx` (sẽ thay), `roleNavigation.ts`.

## Việc
1. `/nhan-su` (CHU) đúng spec §5: bảng, hộp mời, hộp "Link mời" (Sao chép, Gửi qua Zalo, hạn 72 giờ), thao tác dòng, thanh "x/y nhân sự của gói". Lỗi `VUOT_GIOI_HAN_GOI` hiện câu "Gói Dùng thử cho tối đa y nhân sự".
2. Hồ sơ hợp đồng / người ở cùng (`HopDongThaoTac.tsx`) và `congKhai/CongCuDan.tsx` (đang nhắc kích hoạt): nút "Tạo link nhận tài khoản" (thay "Kích hoạt tài khoản"), mở cùng hộp "Link mời".
3. `/nen-tang` (QTHT): danh sách tổ chức (tìm, lọc trạng thái), khoá/mở có lý do, đổi gói/gia hạn, thẻ số liệu, bảng giới hạn gói sửa được.
4. `roleNavigation.ts`: CHU thêm "Nhân sự"; QTHT chỉ còn "Nền tảng" (bỏ "Tài khoản", "Toà nhà", "Nhật ký" nghiệp vụ). Xoá `QuanLyTaiKhoan.tsx` + test.
5. Thông báo lỗi 409 giới hạn gói ở màn tạo toà/phòng hiện có.

## File được sửa
`frontend/src/nhanSu/*` (mới), `frontend/src/nenTang/*` (mới), `frontend/src/roleNavigation.ts`, `frontend/src/App.tsx` (case tuyến), `frontend/src/QuanLyTaiKhoan*.tsx` (xoá), màn hợp đồng/người ở cùng hiện có (chỉ nút), test.

## Test bắt buộc (vitest)
- Mời → hiện link một lần; đóng hộp rồi mở lại không còn link (phải tạo mới).
- Nút Zalo mở đúng URL chia sẻ có link đã mã hoá.
- QTHT không thấy mục nghiệp vụ nào trong menu.
- 409 giới hạn gói hiện đúng câu.

## Nghiệm thu đo được
1. `npm test && npm run build` xanh; `grep -rn "QuanLyTaiKhoan" frontend/src` → 0.
2. Ảnh chụp local: màn Nhân sự có 1 lời mời đang chờ; hộp link; màn Nền tảng có 2 tổ chức.
3. Luồng thật: CHU mời QL → mở link ở cửa sổ ẩn danh → đặt mật khẩu → QL thấy đúng toà được giao.

## Rủi ro
- Link mời chỉ hiện một lần: người dùng lỡ đóng → phải có nút "Tạo link mới" rõ ràng ở dòng.

**Phụ thuộc:** S3. **Song song:** S5, S6, S9.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
