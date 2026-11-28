# S3 — Mã tham gia, thành viên, QTHT nền tảng (backend)

**Mục tiêu:** tổ chức phát mã tham gia theo vai/toà/hồ sơ (có hạn, số lần, thu hồi, duyệt); Chủ/Quản lý thêm người bằng email mà không lộ ai đã có tài khoản; CHU duyệt/khoá/đổi toà thành viên; QTHT chỉ thấy/khoá tổ chức và số đếm. Gỡ màn quản lý người dùng của QTHT.

**Đọc trước:** spec §0 (E3, E7, E8, E10), §1.1 (`MA_THAM_GIA`), §1.4 (`NGUOI_DUNG`), §3 (dòng "Cấp link đặt lại cho tài khoản cũ"), §4, §5.1, §7, §10, §11; rà soát H9, H13; plan §2. Code đã gộp: S1 (`PhanQuyenToaService.kiemTraCungToChuc`, `support/HaiToChucFixture.java`), S2 (`MaDungMotLanService`, `EmailGiaoDich`, `SauXacThucEmail`, filter rate limit, `CURRENT_ACCOUNT_ATTRIBUTE`).

**Worktree/nhánh** (sau khi S1, S2 đã gộp): `git worktree add ../Ardo-s3 -b saas/s3-thanh-vien saas/spec`.

## Việc
1. `V67__ma_tham_gia.sql`: bảng `MA_THAM_GIA` đúng spec §1.1; FK `NGUOI_DUNG.ma_tham_gia_id → MA_THAM_GIA(id)`.
2. Gói `thamgia/`: `MaThamGiaService` — sinh mã 10 ký tự Crockford base32 từ `SecureRandom`, chuẩn hoá khi nhập (in hoa, bỏ `-`/khoảng trắng, O→0, I/L→1), lưu sha256 + 4 ký tự cuối. Endpoint spec §4.1: `POST/GET /api/ma-tham-gia`, `POST /api/ma-tham-gia/{id}/thu-hoi`, `POST /api/tham-gia/xem`, `POST /api/tham-gia`. Quyền: CHU mọi vai; QL chỉ `NGUOI_THUE` cho hồ sơ có hợp đồng ở toà được giao. Nhập mã trong một transaction với `SELECT … FOR UPDATE` trên hàng mã; mọi lý do mã không dùng được trả cùng 404.
3. Rate limit (đăng ký nhóm vào filter của S2): `tham-gia/**` 30 request/giờ/IP; `thanh-vien/moi` 30/giờ/tổ chức. Giới hạn **10 lần sai/giờ/tài khoản** đếm trong `MaThamGiaService` (chỉ lần trả 404 mới trừ, dùng chung kiểu bucket của S2), quá → 429.
4. Gói `thanhvien/`: `GET /api/thanh-vien` (CHU; có tham số `trangThai`), `POST /api/thanh-vien/moi` (spec §4.3, luôn 202 cùng thân, thư gửi bất đồng bộ), `POST /api/thanh-vien/{id}/duyet`, `/tu-choi`, `PUT /api/thanh-vien/{id}/toa-nha`, `POST /api/thanh-vien/{id}/khoa`, `/mo-khoa` (tăng `NGUOI_DUNG.phien_ban_token`; không khoá chính mình), `POST /api/thanh-vien/{id}/cap-lai-mat-khau` (chỉ tài khoản không email mà mọi thành viên ở tổ chức người cấp, spec §3). Mọi id đi qua `kiemTraCungToChuc` → 404. Danh sách không trả họ tên của thành viên `CHO_NHAN` và lời mời bằng email chưa có tài khoản; cả hai hiện cùng dạng "email che + chờ nhận".
5. Lời mời phía người được mời: `POST /api/tai-khoan/loi-moi/{nguoiDungId}/nhan` (→ `HOAT_DONG`, trả token đã chọn tổ chức đó), `/tu-choi` (xoá hàng + quyền toà). Cài `SauXacThucEmail`: khi email xác thực, mọi `MA_THAM_GIA` còn hạn có `email_rang_buoc` = email đó → thành viên `CHO_NHAN`, đánh dấu mã đã dùng.
6. Gói `nentang/`: endpoint spec §7, chỉ QTHT; truy vấn chỉ trả **số đếm** (SQL `COUNT`, không trả hàng nghiệp vụ). Lệnh khởi tạo QTHT `--ardo.khoi-tao-qtht=<email>` / `ARDO_QTHT_EMAIL` (spec §7: tài khoản `CHO_XAC_THUC` + thành viên QTHT + in link một lần; chạy lại không tạo trùng).
7. Xoá `nguoidung/QuanLyNguoiDungController`, `QuanLyNguoiDungService`, `ThongTinQuanLyNguoiDung`, `YeuCauQuanLyNguoiDung` và test của chúng; giữ `GET /api/nguoi-dung/vai-tro` nếu frontend còn dùng (chuyển sang `thanhvien/`).
8. Nhật ký spec §10: `TAO_MA_THAM_GIA`, `THU_HOI_MA_THAM_GIA`, `THAM_GIA_TO_CHUC`, `MOI_THANH_VIEN`, `NHAN_LOI_MOI`, `DUYET_THANH_VIEN`, `TU_CHOI_THANH_VIEN`, `DOI_TOA_THANH_VIEN`, `KHOA_THANH_VIEN`, `CAP_LAI_MAT_KHAU`, `KHOA_TO_CHUC`.

## File được sửa
`backend/src/main/resources/db/migration/V67__ma_tham_gia.sql`, `backend/src/main/java/com/prj1/ccm/{thamgia,thanhvien,nentang}/**` (mới), `nguoidung/QuanLyNguoiDung*` + `ThongTinQuanLyNguoiDung` + `YeuCauQuanLyNguoiDung` (xoá), `auth/{NguoiDungRepository,AuthWebConfig}.java` (truy vấn thành viên, danh sách mức tài khoản), `config/RateLimit*.java` (chỉ đăng ký nhóm), test + bảng mẫu `TachToChucIntegrationTest`/`DanhMucEndpointTest`.

## Test bắt buộc
- Mã: tạo → chỉ trả mã gốc một lần, DB chỉ có sha256; nhập đúng → thành viên đúng vai/toà/hồ sơ; QUAN_LY → `CHO_DUYET`, vào được sau khi CHU duyệt; hết hạn / thu hồi / dùng hết / sai → 404 cùng thân; mã nhiều lần dùng đúng `so_lan_toi_da` lần, lần kế 404; hai request nhập cùng mã một lần chạy song song → đúng một thành viên được tạo.
- Đã là thành viên tổ chức → 409; hồ sơ người thuê đã có người nhận → 409; `email_rang_buoc` khác email tài khoản → 404.
- QL tạo mã QUAN_LY/THO → 403; QL tạo mã NGUOI_THUE cho hồ sơ ngoài toà được giao → 404; CHU tạo mã cho toà/hồ sơ của tổ chức khác → 404.
- Đoán mã: lần sai thứ 11 trong giờ của một tài khoản → 429.
- Thêm bằng email: email có tài khoản và email chưa có → **thân phản hồi giống hệt**, thời gian chênh trung vị < 20 ms (20 lượt mỗi bên); `GET /api/thanh-vien` hiện hai lời mời cùng dạng, không có họ tên; người có tài khoản bấm Nhận → `HOAT_DONG`; người chưa có đăng ký + xác thực → thấy `CHO_NHAN` trong `GET /api/tai-khoan/to-chuc`.
- Khoá thành viên M ở A → token của M@A 401/403 ở request kế; token của M@B vẫn 2xx.
- `cap-lai-mat-khau` cho tài khoản có email, hoặc có thành viên ở tổ chức khác → 404.
- QTHT gọi mọi endpoint nghiệp vụ (`/api/toa-nha`, `/api/hop-dong`, `/api/nhat-ky-thao-tac`, `/api/thanh-vien` …) → 403/404; `GET /api/nen-tang/to-chuc` không chứa tên toà/người thuê (dò bằng marker).
- Khoá tổ chức → request kế của CHU tổ chức đó 403 `TO_CHUC_BI_KHOA`; tài khoản đó vẫn chuyển được sang tổ chức khác của mình.
- Lệnh khởi tạo QTHT chạy 2 lần không tạo trùng.
- `TachToChucIntegrationTest` + `DanhMucEndpointTest` xanh với mọi endpoint mới (mã tham gia của A nằm trong dữ liệu A của fixture).

## Nghiệm thu đo được
1. Lệnh backend ở plan §2 quy tắc 5 xanh; ghi số `@Test` trước → sau.
2. `grep -rn "QuanLyNguoiDung" backend/src` → 0.
3. Local `FRONTEND_PORT=5183 ARDO_EMAIL_PROVIDER=log docker compose -p ardo-s3 up -d --build`: bằng `curl`, CHU tạo mã THO → tài khoản thứ hai nhập mã → `GET /api/tai-khoan/to-chuc` của người đó có tổ chức mới; dán lệnh + JSON (che token, mã). Kèm JSON mẫu `GET /api/nen-tang/to-chuc`.

## Rủi ro
- Nhập mã đồng thời: khoá hàng mã bằng `SELECT … FOR UPDATE` trong cùng transaction tạo thành viên.
- Thư mời gửi bất đồng bộ: lỗi gửi chỉ ghi log, không đổi phản hồi.

**Phụ thuộc:** S1, S2. **Song song:** S5, S6. Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do.
