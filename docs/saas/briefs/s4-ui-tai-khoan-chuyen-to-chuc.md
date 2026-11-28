# S4 — UI tài khoản, màn Bắt đầu, nhập mã, bộ chuyển tổ chức, onboarding, chỗ cắm landing

**Mục tiêu:** người dùng đi hết các luồng spec §2–§4 trên giao diện: đăng ký bằng email → xác thực + đặt mật khẩu → màn Bắt đầu (tạo tổ chức / nhập mã / nhận lời mời) → app; người thuộc nhiều tổ chức chuyển qua lại bằng bộ chuyển ở khung app; `/` là trang bán Ardo tối thiểu. Không còn màn SMS. (Gộp lô S9 cũ.)

**Đọc trước:** spec §0 (C2, C3, C8), §2, §3, §4.1 (xem trước/nhập mã), §4.3 (nhận/từ chối lời mời), §6 (Bắt đầu, onboarding, bộ chuyển), §9 (giao diện `/`), §12; plan §2. Code hiện có: `App.tsx` (đăng nhập, `TopBar` ở dòng ~413), `TaiKhoanTruyCap.tsx`, `authSession.ts`, `api.ts`, `dinhTuyen.ts` (`:113` người đã đăng nhập vào `/`), `congKhai/tuyen.ts`, `design/shell/TopBar.tsx`, `docs/design/ui-redesign/landing/README.md`. API thật của S2/S3 đã gộp: đọc controller `auth/`, `tochuc/`, `thamgia/`, `thanhvien/` trước khi gọi.

**Worktree/nhánh** (sau khi S2, S3, S6 đã gộp): `git worktree add ../Ardo-s4 -b saas/s4-ui-tai-khoan saas/spec && cd ../Ardo-s4/frontend && npm ci`.

## Việc
1. Tuyến công khai trong `congKhai/tuyen.ts` + `App.tsx`: `/dang-ky`, `/xac-thuc-email`, `/quen-mat-khau`, `/dat-lai-mat-khau`, `/tham-gia`. Trang có `#ma=…`: đọc `ma` từ `location.hash` rồi xoá hash ngay (`history.replaceState`). `/tham-gia#ma=…` khi chưa đăng nhập: cất mã vào `sessionStorage`, đưa sang đăng nhập/đăng ký, đăng nhập xong quay lại `/tham-gia` với mã đó.
2. Đăng ký: họ tên, email, SĐT tuỳ chọn (không có ô mật khẩu) → màn "Kiểm tra email" giống hệt cho mọi email.
3. Xác thực email: gọi `xac-thuc-email/xem` để hiện "Đặt mật khẩu cho n***@…", mật khẩu 2 lần (hiện/ẩn) → token → màn Bắt đầu (hoặc thẳng app nếu đã có thành viên do lời mời được nhận).
4. Đăng nhập: ô "Email" (chữ phụ: "Tài khoản cũ dùng số điện thoại"), gửi `dinhDanh`. `dangChon = null` → `/bat-dau`; có → trang đầu theo vai.
5. `/bat-dau` (spec §6): thẻ "Tạo tổ chức của tôi" (`POST /api/to-chuc` → onboarding), thẻ "Nhập mã tham gia" (ô mã `XXXXX-XXXXX`, chấp nhận gõ thường/thiếu gạch → `tham-gia/xem` hiện tên tổ chức, vai, toà/phòng, tên che → Xác nhận → `tham-gia`; `CHO_DUYET` → câu "Đang chờ chủ duyệt"), khối "Lời mời đang chờ" (Nhận / Từ chối).
6. Bộ chuyển tổ chức trong `design/shell/TopBar.tsx` (spec §6): nguồn `GET /api/tai-khoan/to-chuc`; chọn → `chuyen-to-chuc` → lưu token mới → `window.location.assign(<trang đầu theo vai>)` (nạp lại trang, không giữ state của tổ chức trước). Mục "Chờ chủ duyệt"/"Tạm khoá" mờ, "Lời mời (n)", "Nhập mã tham gia", "Tạo tổ chức mới" (hai mục sau sang `/bat-dau`). Một tổ chức: chỉ hiện tên, không mũi tên.
7. Onboarding sau "Tạo tổ chức" (CHU, tổ chức chưa có toà): 3 bước — tạo toà đầu tiên → thêm phòng (màn tạo phòng hàng loạt có sẵn) → mời thành viên (sang `/thanh-vien`, bỏ qua được).
8. Lỗi chung trong `api.ts`: 429 → "Thử lại sau N phút" (từ `Retry-After`); 403 `TO_CHUC_BI_KHOA` → màn "Tổ chức đang tạm khoá" có nút chuyển tổ chức khác nếu có; 403 `CHUA_CHON_TO_CHUC` → `/bat-dau`.
9. Xoá màn kích hoạt bằng mã SMS trong `TaiKhoanTruyCap.tsx` (giữ phần trợ giúp nếu còn dùng) và mọi lời gọi `/kich-hoat`.
10. Chỗ cắm landing: `congKhai/TrangBanArdo.tsx` — component không prop, export mặc định; nội dung tạm: logo Ardo (file S6 đã chép), một câu mô tả, nút "Dùng thử miễn phí" → `/dang-ky`, "Tìm phòng" → `/tim-phong`, link "Đăng nhập". Dùng `CongKhaiKhung` + token có sẵn, không thêm thư viện. Comment đầu file: `// Fable thay nội dung file này; giữ: export default, không prop, 3 CTA và đích của chúng.` `tuyen.ts`: `/` → `{loai:'trang-ban'}`; `TrangChu.tsx` thôi gắn `/` (giữ file). `dinhTuyen.ts:113`: người đã đăng nhập vào `/` vẫn đi trang đầu theo vai.
11. Màu: nút chính Mực `#14181D`; Đồng `#B98D4F` chỉ cho điểm nhấn (vd chấm tổ chức đang chọn), không cho chữ/nút trên nền sáng.

## File được sửa
`frontend/src/congKhai/{tuyen.ts,TrangBanArdo.tsx (mới)}`, `frontend/src/App.tsx`, `frontend/src/authSession.ts`, `frontend/src/api.ts`, `frontend/src/TaiKhoanTruyCap.tsx`, `frontend/src/dinhTuyen.ts`, `frontend/src/design/shell/TopBar.tsx`, file mới `frontend/src/taiKhoan/*.tsx`, test `*.test.tsx`/`*.test.ts` tương ứng, `docs/saas/evidence/s4/` (ảnh). Không đụng backend, không đụng tuyến `/thanh-vien`, `/nen-tang` (S8).

## Test bắt buộc (vitest)
- Mỗi màn gửi đúng payload theo controller thật; hiện đúng kết quả 202/400/404/409/429.
- `ma` trong hash bị xoá khỏi URL sau khi đọc; mã `/tham-gia` được giữ qua bước đăng nhập.
- Đăng ký không có ô mật khẩu; màn "Kiểm tra email" giống hệt cho hai email khác nhau.
- Đăng nhập `dangChon = null` → `/bat-dau`; có → trang đầu theo vai.
- Nhập mã: xem trước hiện tên che; `CHO_DUYET` hiện câu chờ duyệt; 404 hiện một câu chung.
- Bộ chuyển: chọn tổ chức → gọi `chuyen-to-chuc`, lưu token mới, gọi `location.assign`; mục `CHO_DUYET`/`BI_KHOA` không bấm được; 1 tổ chức không có nút mở.
- 403 `CHUA_CHON_TO_CHUC` → `/bat-dau`; 403 `TO_CHUC_BI_KHOA` → màn tạm khoá.
- `/` chưa đăng nhập render `TrangBanArdo`, 3 CTA đúng `href`; đã đăng nhập → trang đầu theo vai; `dinhTuyen.test.ts` cũ xanh.
- `App.dangNhap.test.tsx` cũ cập nhật theo nhãn mới, vẫn xanh.

## Nghiệm thu đo được
1. `cd frontend && npx tsc -b && npx vitest run && npm run build` xanh; ghi số test trước → sau.
2. Local (`FRONTEND_PORT=5184 ARDO_EMAIL_PROVIDER=log docker compose -p ardo-s4 up -d --build`, link thư lấy từ `docker compose -p ardo-s4 logs backend | grep HopThuDev`), chụp ảnh lưu `docs/saas/evidence/s4/` (đánh số): `/` → đăng ký → kiểm tra email → đặt mật khẩu → Bắt đầu → tạo tổ chức → onboarding bước 1; tài khoản thứ hai nhập mã THO (tạo bằng `curl` theo S3) → bộ chuyển mở ra có 2 tổ chức → chuyển → trang đầu của tổ chức kia; quên mật khẩu → đặt lại → đăng nhập. Mỗi ảnh một dòng mô tả trong báo cáo.
3. Ở 390 px chiều ngang mọi màn mới không cuộn ngang (ảnh 390 cho Bắt đầu, bộ chuyển, `/`); `/` thêm một ảnh 1440.

## Rủi ro
- Lệch hợp đồng API: đọc controller thật của S2/S3; lệch với spec thì làm theo code, ghi vào báo cáo, không tự đoán.
- Nạp lại trang khi chuyển tổ chức làm mất form đang nhập dở: chấp nhận (an toàn hơn giữ state).

**Phụ thuộc:** S2, S3 (S6 gộp trước vì cùng sửa `TopBar.tsx`). **Song song:** S8 (gộp sau sẽ rebase `App.tsx`). Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả + đường dẫn ảnh · việc chưa làm và lý do.
