# S8 — UI Thành viên + mã tham gia, màn Nền tảng (QTHT), nút "Mời vào Ardo"

**Mục tiêu:** CHU quản lý thành viên và mã tham gia trên giao diện (thêm bằng email, tạo/thu hồi mã, duyệt, khoá, đổi toà); CHU/QL mời người thuê từ hồ sơ hợp đồng; QTHT có màn Nền tảng thay màn Tài khoản.

**Đọc trước:** spec §0 (C8, E7, E8, E10), §4, §6 (Thành viên, nút ở hồ sơ), §7; plan §2; API thật của S3 (đọc controller `thamgia/`, `thanhvien/`, `nentang/`); `QuanLyTaiKhoan.tsx` (sẽ thay), `roleNavigation.ts`, `HopDongThaoTac.tsx`, `congKhai/CongCuDan.tsx`.

**Worktree/nhánh** (sau khi S3 đã gộp): `git worktree add ../Ardo-s8 -b saas/s8-ui-thanh-vien saas/spec && cd ../Ardo-s8/frontend && npm ci`.

## Việc
1. `/thanh-vien` (CHU) đúng spec §6, hai tab:
   - *Thành viên*: bảng (Họ tên · Email che · Vai · Toà (QL) · Trạng thái · thao tác Duyệt/Từ chối, Đổi toà, Khoá/Mở, Cấp link đặt lại mật khẩu — chỉ hiện khi API cho phép). Lời mời đang chờ hiện "Đã mời n***@… · chờ nhận", không có họ tên. Nút chính "Thêm thành viên": email + vai + toà (QL) → luôn hiện "Đã gửi lời mời tới …".
   - *Mã tham gia*: bảng (4 ký tự cuối, vai, toà/hồ sơ, đã dùng/tối đa, hạn, trạng thái, người tạo, Thu hồi có xác nhận). Nút "Tạo mã tham gia" (vai, toà, số lần, hạn ngày, cần duyệt — QUAN_LY khoá bật). Hộp mã vừa tạo: mã chữ lớn `XXXXX-XXXXX`, link, Sao chép, Gửi qua Zalo, "Dùng được đến dd/mm, n lần. Mã chỉ hiện một lần"; đóng hộp là mất mã.
2. Hồ sơ hợp đồng / người ở cùng (`HopDongThaoTac.tsx`) và `congKhai/CongCuDan.tsx` (đang nhắc kích hoạt): nút "Mời vào Ardo" (thay "Kích hoạt tài khoản") → hộp hai lựa chọn "Gửi tới email" / "Tạo mã cho người này" (mã NGUOI_THUE 1 lần → hộp mã như trên). Hồ sơ đã có người nhận: hiện "Đã nhận bởi …".
3. `/nen-tang` (QTHT): danh sách tổ chức (tìm, lọc trạng thái, số đếm), khoá/mở có lý do, thẻ số liệu `GET /api/nen-tang/so-lieu`.
4. `roleNavigation.ts`: CHU thêm "Thành viên"; QTHT chỉ còn "Nền tảng" (bỏ "Tài khoản", "Toà nhà", "Nhật ký" nghiệp vụ). Tuyến `/thanh-vien`, `/nen-tang` trong `App.tsx`. Xoá `QuanLyTaiKhoan.tsx` + test.
5. Màu: nút chính Mực; Đồng chỉ cho điểm nhấn (vd viền mã vừa tạo); trạng thái dùng màu sẵn có của app.

## File được sửa
`frontend/src/thanhVien/*` (mới), `frontend/src/nenTang/*` (mới), `frontend/src/roleNavigation.ts`, `frontend/src/App.tsx` (chỉ case tuyến), `frontend/src/QuanLyTaiKhoan*.tsx` (xoá), `frontend/src/HopDongThaoTac.tsx`, `frontend/src/congKhai/CongCuDan.tsx` (chỉ nút), `frontend/src/api.ts` (hàm gọi API mới), test, `docs/saas/evidence/s8/` (ảnh). Không đụng backend, không đụng tuyến công khai và `TopBar.tsx` (S4).

## Test bắt buộc (vitest)
- Tạo mã → hiện mã một lần; đóng hộp rồi mở lại không còn mã (phải tạo mới).
- Nút Zalo mở đúng URL chia sẻ có link đã mã hoá.
- Thêm thành viên: hai email khác nhau (API trả cùng 202) → cùng một câu "Đã gửi lời mời".
- Lời mời chờ nhận không hiện họ tên; mã QUAN_LY không tắt được "cần duyệt".
- Duyệt / Từ chối / Khoá gọi đúng endpoint và cập nhật dòng.
- QTHT không thấy mục nghiệp vụ nào trong menu.

## Nghiệm thu đo được
1. `cd frontend && npx tsc -b && npx vitest run && npm run build` xanh; `grep -rn "QuanLyTaiKhoan" frontend/src` → 0; ghi số test trước → sau.
2. Local (`FRONTEND_PORT=5188 ARDO_EMAIL_PROVIDER=log docker compose -p ardo-s8 up -d --build`), ảnh lưu `docs/saas/evidence/s8/`: tab Thành viên có 1 người chờ duyệt + 1 lời mời chờ nhận; hộp mã vừa tạo; tab Mã tham gia; màn Nền tảng có 2 tổ chức.
3. Luồng thật: CHU tạo mã QUAN_LY cho toà X → cửa sổ ẩn danh: đăng ký tài khoản mới (link từ `docker compose -p ardo-s8 logs backend | grep HopThuDev`), nhập mã bằng `curl POST /api/tham-gia` (S4 chưa có thì dùng `curl`) → CHU thấy "Chờ duyệt" → Duyệt → QL đăng nhập thấy đúng toà X. Dán lệnh + ảnh.

## Rủi ro
- Mã chỉ hiện một lần: người dùng lỡ đóng → dòng mã có nút "Thu hồi" và nút chính "Tạo mã tham gia" luôn thấy.
- `App.tsx` S4 cũng sửa: lô gộp sau rebase, giữ cả hai nhóm tuyến.

**Phụ thuộc:** S3. **Song song:** S4. Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả + đường dẫn ảnh · việc chưa làm và lý do.
