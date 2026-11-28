# S3 — API Nhân sự, QTHT nền tảng, giới hạn gói (backend)

**Mục tiêu:** CHU quản lý nhân sự trong tổ chức mình; QTHT chỉ thấy/khoá tổ chức và số đếm; gói Dùng thử chặn đúng 3 thao tác.

**Đọc trước:** spec §5, §6, §7; rà soát H9, H13.

## Việc
1. Gói `nhansu/`: `NhanSuController` + service: `GET /api/nhan-su`, `POST /api/nhan-su/loi-moi`, `PUT /api/nhan-su/{id}/toa-nha`, `POST /api/nhan-su/{id}/lien-ket-moi`, `POST /api/nhan-su/{id}/cap-lai-lien-ket`, `/khoa`, `/mo-khoa`. Chỉ CHU; mọi id đi qua `kiemTraCungToChuc`. Không cho khoá chính mình.
2. `POST /api/nguoi-thue/{id}/loi-moi` (CHU/QL có quyền toà của một hợp đồng của người đó, hoặc CHU cùng tổ chức) và `cap-lai-lien-ket` cho người thuê.
3. Gói `nentang/`: endpoint spec §6, chỉ QTHT; truy vấn chỉ trả **số đếm** (viết SQL `COUNT`, không trả hàng nghiệp vụ). Lệnh khởi tạo QTHT `--ardo.khoi-tao-qtht=<email>` / `ARDO_QTHT_EMAIL`.
4. `V67__goi_cuoc_mau.sql` chỉ khi cần đổi số gói (nếu S1 đã seed đủ thì bỏ).
5. `goicuoc/GioiHanGoiService` gọi ở `DanhMucToaNhaService.tao`, `DanhMucPhongService.taoPhong` và `taoPhongHangLoat`, mời nhân sự. Hết dùng thử chặn đúng 3 thao tác đó.
6. Xoá `QuanLyNguoiDungController/Service` và test của chúng (chức năng đã chuyển sang Nhân sự + Nền tảng).
7. Nhật ký: `MOI_NHAN_SU`, `CAP_LAI_LIEN_KET`, `KHOA_NHAN_SU`, `KHOA_TO_CHUC`, `DOI_GOI`.

## File được sửa
`backend/src/main/java/com/prj1/ccm/{nhansu,nentang,goicuoc}/**` (mới), `nguoithue/NguoiThueController.java`, `toanha/{DanhMucToaNhaService,DanhMucPhongService}.java`, `nguoidung/QuanLyNguoiDung*` (xoá), `auth/XacThucService.java` (lệnh khởi tạo nếu đặt ở đây), migration V67 nếu cần, test. Đăng ký handler mới vào bảng mẫu của `TachToChucIntegrationTest`.

## Test bắt buộc
- Mời QL kèm toà của tổ chức khác → 404; mời vượt `toi_da_nhan_su` → 409 `VUOT_GIOI_HAN_GOI`.
- Tạo toà thứ 3 ở gói 2 toà → 409; hết dùng thử: tạo toà 409, **tạo hoá đơn và ghi nhận thanh toán vẫn 2xx**.
- QTHT gọi mọi endpoint nghiệp vụ (`/api/toa-nha`, `/api/hop-dong`, `/api/nhat-ky-thao-tac` …) → 403/404; `GET /api/nen-tang/to-chuc` không chứa tên toà/người thuê (dò bằng marker).
- Khoá tổ chức → request kế của CHU tổ chức đó 403 `TO_CHUC_BI_KHOA`.
- Lệnh khởi tạo QTHT chạy 2 lần không tạo trùng.
- `TachToChucIntegrationTest` + `DanhMucEndpointTest` xanh với endpoint mới.

## Nghiệm thu đo được
1. `./gradlew test` xanh.
2. `grep -rn "QuanLyNguoiDung" backend/src` → 0.
3. Báo cáo kèm JSON mẫu của `GET /api/nen-tang/to-chuc` chạy local.

## Rủi ro
- Đếm giới hạn khi 2 request tạo phòng đồng thời: kiểm trong cùng transaction với `SELECT … FOR UPDATE` trên hàng `TO_CHUC`.

**Phụ thuộc:** S1, S2 (`taoLienKetMoi`). **Song song:** S4, S5, S6.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
