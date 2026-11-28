# 01 — Rà soát tách dữ liệu toàn bộ API (MiniApart → Ardo)

Lần rà 28/11/2026 trên worktree `Ardo-spec`, nhánh `saas/spec` (commit `04ae57d`). Chỉ đọc code, chưa chạy test.

Bản 2 (28/11/2026): chỉ sửa các dòng bị đổi mô hình theo spec bản 2 (danh tính toàn cục `TAI_KHOAN`, `NGUOI_DUNG` thành "thành viên", mã tham gia, bỏ giới hạn gói). Số liệu và lỗ hổng giữ nguyên.

## 1. Số liệu

| Đo | Kết quả | Lệnh / cách đếm |
|---|---|---|
| Controller | 47 file `*Controller.java` | `find backend/src/main/java -name '*Controller*.java'` (không còn `@RestController` nào ngoài các file này) |
| Endpoint | **184** | quét `@Get/Post/Put/Patch/Delete/RequestMapping` kèm `@RequestMapping` cấp lớp (script trong scratch, kết quả là bảng §8) |
| Bảng dữ liệu | 54 (V1–V64) | quét `CREATE TABLE` trong `db/migration` |
| Class gọi `PhanQuyenToaService` | 43 | `grep -rln PhanQuyenToaService` |
| Lỗ hổng vượt phạm vi **đang có** | **7** (H1, H2, H4, H5, H6, H7, H8) | đọc code, mục §3 |
| Điểm **sẽ thành lỗ** khi đa tổ chức | **11** (H3, H9–H18) | mục §4 |

## 2. Kết luận ngắn

1. Code hiện tại đã có một cơ chế phạm vi tốt: **mọi dữ liệu nghiệp vụ đi qua toà**, và quyền vào toà kiểm ở một chỗ (`PhanQuyenToaService.layToaNhaNeuNguoiDungDuocXem`, `toanha/PhanQuyenToaService.java:23-36`, đọc `PHAN_QUYEN_TOA`). 147/184 endpoint được xếp rủi ro thấp: đi qua chỗ này, nhúng `PHAN_QUYEN_TOA` thẳng trong SQL, hoặc chỉ trả dữ liệu của chính người gọi (người thuê, thợ được phân công, người nhận thông báo).
2. Vì vậy cách rẻ và chắc nhất để tách tổ chức là: gắn `to_chuc_id` vào **toà** và **người dùng**, rồi để DB tự cấm một người được phân quyền vào toà của tổ chức khác. Khi đó toàn bộ 147 endpoint kia tự đúng theo tổ chức mà không phải sửa từng cái.
3. Chỗ rò nằm ở các **đối tượng gốc không có đường về toà**: hồ sơ người thuê (`NGUOI_THUE`), tài khoản (`NGUOI_DUNG`, nhất là THO), báo giá sửa chữa, và các chức năng toàn hệ thống của QTHT / trang công khai.
4. Bốn chỗ ngữ cảnh nghi "chỉ kiểm vai CHU mà không kiểm toà" đã đọc lại và **không phải lỗ**:
   - `TaiSanService`: kiểm toà ở `taisan/TaiSanService.java:33,57,83,96,120`.
   - `PcccService`: mọi hàm gọi `kiemTraQuyen` → `phanQuyen.layToaNhaNeuNhanVienDuocXem` ở `antoan/PcccService.java:144-147`.
   - `ChiPhiBaoTriBaoCaoService`: kiểm vai ở `:161`, kiểm toà/phòng ở `:127-138`, SQL nhúng `PHAN_QUYEN_TOA` ở `report/ChiPhiBaoTriBaoCaoRepository.java:54`.
   - `DashboardChuService`: kiểm vai ở `:371`, kiểm toà ở `:76`, và cả 8 truy vấn trong `DashboardChuRepository` (dòng 41, 151, 234, 348, 402, 532, 581, 613) đều có `EXISTS (… PHAN_QUYEN_TOA …)`.
   Ba báo cáo còn lại (`TongQuan`, `CongNo`, `TieuThu`) cũng theo đúng mẫu đó.

## 3. Lỗ hổng đang có (vượt toà ngay hôm nay → vượt tổ chức khi lên SaaS)

| Mã | Ở đâu | Ai khai thác được, làm gì | Sửa | Lô |
|---|---|---|---|---|
| **H1** | `suachua/QuanLyBaoGiaController.java:33-35` `GET /api/yeu-cau-sua-chua/{id}/bao-gia` | **Bất kỳ ai đã đăng nhập** (cả NGUOI_THUE, THO) đọc báo giá của mọi yêu cầu, chỉ cần đoán id tuần tự. Không có kiểm vai, không kiểm toà. | Gọi cùng kiểm tra như `ThoDashboardService.layChungTu` (`:636-642`): THO được phân công hoặc nhân viên có quyền toà | S1 |
| **H2** | `suachua/QuanLyBaoGiaController.java:38-40` `GET …/{id}/thanh-toan-tho` | Như H1, lộ số tiền trả thợ, phương thức, mã chứng từ | Như H1 | S1 |
| **H4** | `nguoithue/NguoiThueRepository.java:137-141` và `:190-194` (nhánh `NOT EXISTS (… HOP_DONG …)`) | Hồ sơ người thuê **chưa có hợp đồng** hiện ra và sửa được bởi **mọi** CHU/QL: danh sách, chi tiết (CCCD, ngày sinh, địa chỉ), sửa, ghi chú liên hệ, tải ảnh giấy tờ. Ảnh hưởng 7 endpoint (`NguoiThueController` ×5, `GhiChuLienHeController` ×2) + `AnhDinhKemService.java:88` | Thêm `NGUOI_THUE.to_chuc_id`; điều kiện phạm vi = cùng tổ chức (và với QL: hồ sơ chưa có hợp đồng vẫn thấy trong tổ chức) | S1 |
| **H5** | `hopdong/HopDongService.java:457` (`POST /api/hop-dong`) | CHU/QL truyền `nguoiThueId` bất kỳ: hệ thống không kiểm hồ sơ đó thuộc ai. Sau khi tạo hợp đồng, hồ sơ "vào phạm vi" theo `coNguoiThueTrongPhamVi` → đọc được toàn bộ PII, và `luuDraftHoSo` ghi đè hồ sơ đó (`:983`) | Kiểm `nguoi_thue.to_chuc_id = toà.to_chuc_id`; trigger DB trên `HOP_DONG` | S1 |
| **H6** | `hopdong/NguoiOCungService.java:98` (`POST /api/hop-dong/{id}/nguoi-o-cung`) | Như H5 cho người ở cùng; cả NGUOI_THUE của hợp đồng cũng gọi được | Như H5; trigger trên `NGUOI_O_CUNG` | S1 |
| **H7** | `toanha/BangGiaDichVuService.java:446` → `BangGiaPhongRepository.java:72` (`DELETE /api/phong/{phongId}/bang-gia/{bangGiaPhongId}`) | Kiểm quyền theo `phongId` của mình nhưng xoá `bangGiaPhongId` bất kỳ → xoá đơn giá phòng của toà/tổ chức khác | `DELETE … WHERE id = ? AND phong_id = ?`, 0 dòng → 404 | S1 |
| **H8** | `nguoithue/NguoiThueService.java:130` → `NguoiThueRepository.java:112-124` | Cảnh báo "trùng số giấy tờ" so với **toàn bộ** NGUOI_THUE → nhập thử một số CCCD là biết người đó có đang thuê ở nơi khác dùng phần mềm không | Chỉ so trong tổ chức | S1 |

## 4. Điểm sẽ thành lỗ khi có nhiều tổ chức

| Mã | Ở đâu | Vì sao thành lỗ | Sửa | Lô |
|---|---|---|---|---|
| H3 | `suachua/DanhSachThoController.java:21` | Trả **mọi** thợ hoạt động (họ tên + SĐT) cho bất kỳ CHU/QL | Lọc `to_chuc_id` người gọi | S1 |
| H9 | `hopdong/NguoiOCungService.java:293-298`; `nguoidung/QuanLyNguoiDungService.java:72,110` | Báo "SĐT đã liên kết tài khoản khác" dựa trên SĐT unique toàn hệ thống (`V2__auth_foundation.sql:4`) → dò được ai đang có tài khoản ở tổ chức khác; tạo tài khoản với mật khẩu ngẫu nhiên không ai biết | Danh tính toàn cục `TAI_KHOAN` (email unique, SĐT chỉ là liên hệ); vào tổ chức bằng mã tham gia hoặc mời bằng email, phản hồi như nhau dù có tài khoản hay không (02 §4) | S1, S2, S3 |
| H10 | `suachua/YeuCauSuaChuaService.java:234-238` | Phân công thợ chỉ kiểm vai THO + hoạt động → gán được thợ tổ chức khác, thợ đó thấy phòng, mô tả, SĐT người thuê | Thợ phải cùng tổ chức (service + trigger) | S1 |
| H11 | `nguoithue/NhatKyThaoTacController.java:32` | QTHT đọc toàn bộ nhật ký nghiệp vụ (giá trị trước/sau) — trái quyết định "QTHT không đọc dữ liệu nghiệp vụ" | QTHT chỉ thấy nhật ký nền tảng (`to_chuc_id IS NULL`) | S1 |
| H12 | `toanha/ToaNhaRepository.java:20-25` | QTHT thấy mọi toà | Bỏ nhánh QTHT | S1 |
| H13 | `nguoidung/QuanLyNguoiDungService.java:48,95,128` | QTHT liệt kê mọi người dùng (cả người thuê) và gán toà bất kỳ cho người bất kỳ | Thay bằng màn Thành viên (CHU, cùng tổ chức) + `/api/nen-tang` | S1 (chặn), S3 (thay) |
| H14 | `publicportal/PublicPortalRepository.java:25-55`, `PublicPortalService.java:127-134` | Trang công khai hiện mọi toà của mọi tổ chức (không có cờ đăng); mỗi lượt GET công khai chạy đồng bộ trạng thái phòng của **mọi** toà (ghi DB) → khách vô danh làm nặng máy theo số tổ chức | Cờ `dang_cong_khai` theo toà; bỏ ghi trong GET | S5 |
| H15 | `PublicPortalService.java:59-101` (`POST /api/public/dat-lich-hen`) | Không giới hạn tần suất → spam lịch hẹn vào bất kỳ tổ chức | Rate limit theo IP + captcha tuỳ chọn | S2, S5 |
| H16 | `V2__auth_foundation.sql:24-43` | Mọi DB mới (cả prod) đều có 5 tài khoản mẫu (QTHT, CHU, QL, THO, NGUOI_THUE) với hash cố định, 2 toà mẫu | Prod: lệnh khởi tạo xoá dữ liệu mẫu V2 + guard không cho chạy prod khi còn tài khoản mẫu | S1, S7 |
| H17 | `billing/TinhHoaDonRepository.java:303-305`, `TaoHoaDonHangLoatService.java:222-224`, ràng buộc `uq_hoa_don_ma_hoa_don` (V22:13) | Mã hoá đơn = mã toà-phòng-kỳ, tìm mã trống trên toàn hệ thống. Khi mã toà chỉ unique theo tổ chức, hai tổ chức cùng đặt "TN-A" sẽ va mã và lộ id hoá đơn của nhau qua hậu tố `-TT<id>` | `HOA_DON.to_chuc_id` + unique (to_chuc_id, ma_hoa_don) + truy vấn lọc theo tổ chức | S1 |
| H18 | `nguoithue/CuTruController.java:68`, `HopDongService.java:983` | Ghi thẳng vào hàng `NGUOI_THUE` (đang dùng chung giữa các toà) | Hết khi NGUOI_THUE thuộc đúng 1 tổ chức (S1) | S1 |

Ngoài bảng: `POST /api/toa-nha` (`DanhMucToaNhaService.java:28-40`) tạo toà không thuộc tổ chức nào và báo "mã toà đã tồn tại" theo toàn hệ thống (`ToaNhaRepository.java:52`); `/api/auth/*` dựa trên SĐT toàn cục + SMS. Hai việc này thuộc thay đổi mô hình (S1, S2), không tính là lỗ.

## 5. "L1" — lớp chặn chung (dùng trong cột "Sửa" của bảng §6)

L1 = ba việc của lô S1, phủ mọi endpoint đi qua toà mà không sửa từng endpoint:

1. `PhanQuyenToaService.layToaNhaNeuNguoiDungDuocXem` so thêm `toa.toChucId == nguoiDung.toChucId` (một dòng, chặn kể cả khi `PHAN_QUYEN_TOA` lỡ có dòng sai).
2. `PHAN_QUYEN_TOA` thêm `to_chuc_id` + FK kép `(nguoi_dung_id, to_chuc_id) → NGUOI_DUNG(id, to_chuc_id)` và `(toa_nha_id, to_chuc_id) → TOA_NHA(id, to_chuc_id)`: DB không cho tạo quyền chéo tổ chức, nên các truy vấn báo cáo/dashboard nhúng `PHAN_QUYEN_TOA` tự đúng.
3. Test chéo tổ chức tự động quét **mọi** endpoint (xem `02-spec.md` §5.4; có cả tài khoản thuộc hai tổ chức).

## 6. Truy vấn "tất cả" (không lọc theo toà)

Quét mọi chuỗi SQL không có tham số `?` (bỏ seeder): phần lớn là đoạn đầu được nối thêm `WHERE … PHAN_QUYEN_TOA …` phía sau. Các truy vấn **thật sự toàn bảng** chạy được bằng vai nghiệp vụ hoặc công khai:

| Truy vấn | Ai chạy | Hiện trạng | Sửa |
|---|---|---|---|
| `NguoiDungRepository.java:56` `SELECT … FROM NGUOI_DUNG ORDER BY id` | QTHT (`/api/nguoi-dung`) | lộ mọi tài khoản | H13 |
| `DanhSachThoController.java:21` `… FROM NGUOI_DUNG WHERE vai_tro='THO'` | CHU, QL | lộ thợ toàn hệ thống | H3 |
| `NguoiThueRepository.java:181+190` nhánh `NOT EXISTS` | CHU, QL | lộ hồ sơ chưa có hợp đồng | H4 |
| `NguoiThueRepository.java:112` đếm trùng CCCD | CHU, QL | oracle CCCD | H8 |
| `ToaNhaRepository.java:20-25` nhánh QTHT | QTHT | mọi toà | H12 |
| `NhatKyThaoTacController.java:53,55` nhánh QTHT | QTHT | mọi nhật ký | H11 |
| `PublicPortalRepository.java:25,49` | công khai | mọi toà/phòng | H14 |
| `TinhHoaDonRepository.java:304` tìm mã hoá đơn | CHU, QL (tạo hoá đơn) | toàn hệ thống | H17 |
| `BaoGiaSuaChuaRepository.findByYeuCauId`, `ThanhToanThoRepository.findByYeuCauId` (gọi từ controller không kiểm) | mọi người đăng nhập | lộ theo id | H1, H2 |
| `NhacTienScheduler` (`@Scheduled`, `thongbao/NhacTienScheduler.java:16`) quét mọi hoá đơn | hệ thống | đúng ý đồ, nhưng nội dung nhắc tiền phải mang tên tổ chức/toà của chính hoá đơn | S6 (mẫu thư) |

## 7. Bảng dữ liệu → tổ chức

| Bảng | Đường về tổ chức (sau thay đổi) | Ghi chú |
|---|---|---|
| TO_CHUC (mới) | chính nó | |
| TOA_NHA | **to_chuc_id** (mới, NOT NULL) | gốc của mọi dữ liệu theo toà |
| TAI_KHOAN (mới) | không thuộc tổ chức | danh tính toàn cục (email, mật khẩu); nối vào tổ chức qua NGUOI_DUNG |
| NGUOI_DUNG | **to_chuc_id** (mới; NULL chỉ cho QTHT) + **tai_khoan_id** (mới) | từ bản 2 là **thành viên**: một tài khoản trong một tổ chức, mang vai; mọi `nguoi_dung_id` ở bảng khác trỏ thành viên |
| MA_THAM_GIA (mới) | **to_chuc_id** | mã do tổ chức phát để người khác vào |
| NGUOI_THUE | **to_chuc_id** (mới, NOT NULL) | gốc hồ sơ người thuê; hiện KHÔNG có đường về toà khi chưa có hợp đồng |
| NHAT_KY_THAO_TAC | **to_chuc_id** (mới, NULL = nhật ký nền tảng) | toa_nha_id đang nullable nên không suy ra được |
| HOA_DON | **to_chuc_id** (mới, trigger điền từ hợp đồng→phòng→toà) | chỉ để unique (to_chuc_id, ma_hoa_don) |
| PHAN_QUYEN_TOA | **to_chuc_id** (mới) + FK kép về NGUOI_DUNG và TOA_NHA | DB tự chặn gán toà khác tổ chức |
| PHONG, DICH_VU, KY_THANH_TOAN, THONG_BAO_CHUNG, LICH_HEN_XEM_PHONG, PCCC_HO_SO, PCCC_THIET_BI, PCCC_KIEM_TRA, CAU_HINH_BEN_A_TOA_NHA, MAU_HOP_DONG, DIEM_DO_DUNG_CHUNG, CANH_BAO_TIEU_THU | toa_nha_id → TOA_NHA | có sẵn |
| BANG_GIA, BANG_GIA_BAC_THANG | dich_vu → toà | |
| HOP_DONG | phong → toà (+ trigger: nguoi_thue cùng tổ chức) | |
| HOP_DONG_DICH_VU, HOP_DONG_HO_SO, HOP_DONG_PHU_LUC, KHOAN_PHAT_SINH, SO_DU_KHA_DUNG, GIAO_DICH_COC | hop_dong → phòng → toà | |
| NGUOI_O_CUNG | hop_dong → toà (+ trigger: nguoi_thue cùng tổ chức) | |
| CHI_SO_DICH_VU, NHAN_KHAU_KY, XAC_NHAN_CANH_BAO_CHI_SO | kỳ/phòng → toà | |
| CHI_TIET_HOA_DON, CHI_TIET_HOA_DON_BAC_THANG, THANH_TOAN, NHAC_TIEN_MOC, NHAT_KY_NHAC_TIEN, BAO_DA_CHUYEN | hoa_don → … → toà | |
| YEU_CAU_SUA_CHUA | phong → toà (+ trigger: thợ/người tiếp nhận cùng tổ chức) | |
| BAO_GIA_SUA_CHUA, DONG_BAO_GIA_SUA_CHUA, THANH_TOAN_THO | yêu cầu → phòng → toà | |
| TAI_SAN_PHONG, BIEN_BAN_BAN_GIAO_TAI_SAN, CHI_TIET_BIEN_BAN_TAI_SAN | phòng/hợp đồng → toà | |
| BANG_GIA_PHONG | phòng → toà | |
| CHI_SO_DUNG_CHUNG, CANH_BAO_TIEU_THU_LICH_SU | điểm đo → toà | |
| GHI_CHU_LIEN_HE | nguoi_thue → tổ chức | |
| THONG_BAO | nguoi_nhan → NGUOI_DUNG.to_chuc_id | |
| ANH_DINH_KEM | đa hình (doi_tuong_loai, doi_tuong_id) → đối tượng | thêm loại PHONG cho ảnh đăng phòng |
| KICH_HOAT_TAI_KHOAN, DAT_LAI_MAT_KHAU, LAN_DANG_NHAP_SAI | nguoi_dung | hai bảng đầu thôi ghi khi có MA_DUNG_MOT_LAN (gắn TAI_KHOAN) |
| THEO_DOI_DANG_NHAP | khoá theo SĐT/email (không theo tổ chức) | cố ý: chống dò mật khẩu không phụ thuộc tổ chức |

## 8. Bảng đủ 184 endpoint

Cột "Hiện kiểm tra": cái code đang kiểm (đọc tới service/repository). "Thấp — đi qua toà": an toàn theo tổ chức ngay khi có L1. QL = QUAN_LY.

| # | Endpoint | Vai được phép | Hiện kiểm tra | Rủi ro chéo tổ chức | Cách sửa | Khai báo |
|---|---|---|---|---|---|---|
| 1 | `GET /api/toa-nha/{toaNhaId}/pccc` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (PcccService:144-147) | Thấp — đi qua toà | L1 | `PcccController.java:22` |
| 2 | `POST /api/toa-nha/{toaNhaId}/pccc/ho-so` | CHU | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (PcccService:144-147) | Thấp — đi qua toà | L1 | `PcccController.java:24` |
| 3 | `GET /api/toa-nha/{toaNhaId}/pccc/ho-so/{id}/tep` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (PcccService:144-147) | Thấp — đi qua toà | L1 | `PcccController.java:28` |
| 4 | `POST /api/toa-nha/{toaNhaId}/pccc/thiet-bi` | CHU | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (PcccService:144-147) | Thấp — đi qua toà | L1 | `PcccController.java:36` |
| 5 | `PUT /api/toa-nha/{toaNhaId}/pccc/thiet-bi/{id}` | CHU | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (PcccService:144-147) | Thấp — đi qua toà | L1 | `PcccController.java:40` |
| 6 | `POST /api/toa-nha/{toaNhaId}/pccc/kiem-tra` | CHU | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (PcccService:144-147) | Thấp — đi qua toà | L1 | `PcccController.java:44` |
| 7 | `PUT /api/toa-nha/{toaNhaId}/pccc/lich-kiem-tra` | CHU | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (PcccService:144-147) | Thấp — đi qua toà | L1 | `PcccController.java:48` |
| 8 | `POST /api/auth/login` | Công khai | Khoá theo SĐT sau 5 lần sai (XacThucService:83-101) | MỚI: SĐT unique toàn hệ thống (V2:4) → 1 người không thể có tài khoản ở 2 tổ chức | L2: tài khoản toàn cục, đăng nhập email (SĐT cho tài khoản cũ) + bộ chuyển tổ chức | `AuthController.java:30` |
| 9 | `POST /api/auth/kich-hoat` | Công khai | Mã kích hoạt gửi SMS (KichHoatTaiKhoanService:44); chưa có kênh → 503 | MỚI: luồng SMS bỏ | L2: thay bằng mã tham gia / mời bằng email | `AuthController.java:41` |
| 10 | `GET /api/auth/me` | Đã đăng nhập | Chính mình | Thấp | Thêm toChuc vào payload | `AuthController.java:53` |
| 11 | `POST /api/auth/quen-mat-khau` | Công khai | Luôn trả 202, giới hạn 60 giây/5 lần trong 15 phút (DatLaiMatKhauService:35-36) | MỚI: OTP qua SMS | L2: link email; tài khoản cũ không email → quản lý cấp link (chỉ khi tài khoản chỉ thuộc tổ chức đó) | `DatLaiMatKhauController.java:12` |
| 12 | `POST /api/auth/dat-lai-mat-khau` | Công khai | OTP 6 số, 5 lần thử, hạn 300 giây | MỚI | L2 | `DatLaiMatKhauController.java:18` |
| 13 | `GET /api/auth/local/ma-xac-thuc` | QTHT (chỉ profile local) | Vai | MỚI: QTHT đọc mã của bất kỳ SĐT | L2: thay bằng hộp thư dev (local) | `LocalMaXacThucController.java:20` |
| 14 | `POST /api/hop-dong/{hopDongId}/giao-dich-coc` | CHU, QL | Toà của hợp đồng | Thấp — đi qua toà | L1 | `GiaoDichCocController.java:36` |
| 15 | `GET /api/hop-dong/{hopDongId}/giao-dich-coc` | CHU, QL | Toà của hợp đồng | Thấp — đi qua toà | L1 | `GiaoDichCocController.java:54` |
| 16 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/tinh-thu` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) + hoá đơn thuộc toà/kỳ | Thấp — đi qua toà | L1 | `HoaDonController.java:65` |
| 17 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/tao-hang-loat` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | MỚI H17: mã hoá đơn = mã toà-phòng-kỳ, tìm mã trống toàn hệ thống (TinhHoaDonRepository:303-305) | unique (to_chuc_id, ma_hoa_don) | `HoaDonController.java:86` |
| 18 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/phat-hanh-hang-loat` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) + hoá đơn thuộc toà/kỳ | Thấp — đi qua toà | L1 | `HoaDonController.java:106` |
| 19 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/phat-hanh` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) + hoá đơn thuộc toà/kỳ | Thấp — đi qua toà | L1 | `HoaDonController.java:126` |
| 20 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/noi-dung` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) + hoá đơn thuộc toà/kỳ | Thấp — đi qua toà | L1 | `HoaDonController.java:148` |
| 21 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/huy` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) + hoá đơn thuộc toà/kỳ | Thấp — đi qua toà | L1 | `HoaDonController.java:175` |
| 22 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/thanh-toan` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) + hoá đơn thuộc toà/kỳ | Thấp — đi qua toà | L1 | `HoaDonController.java:199` |
| 23 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/ma-qr-chuyen-khoan` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) + hoá đơn thuộc toà/kỳ | Thấp — đi qua toà | L1 | `HoaDonController.java:224` |
| 24 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/ma-qr-chuyen-khoan/xem` | Công khai (bỏ qua interceptor, AuthWebConfig:28) | Chữ ký HMAC toà:kỳ:hoá đơn:hạn (MaQrChuyenKhoanService:118-137) | Thấp | — | `HoaDonController.java:249` |
| 25 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}` | CHU, QL, NGUOI_THUE | Toà (nhân viên) / nguoiThueId (HoaDonChiTietService:111-118) | Thấp — đi qua toà | L1 | `HoaDonController.java:283` |
| 26 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/xuat-pdf` | CHU, QL, NGUOI_THUE | Như chi tiết | Thấp — đi qua toà | L1 | `HoaDonController.java:303` |
| 27 | `GET /api/hoa-don` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `HoaDonDanhSachController.java:31` |
| 28 | `POST /api/hop-dong/{hopDongId}/khoan-phat-sinh` | CHU, QL | Toà của hợp đồng | Thấp — đi qua toà | L1 | `KhoanPhatSinhController.java:33` |
| 29 | `GET /api/hoa-don/{hoaDonId}/thanh-toan` | CHU, QL | Toà của hoá đơn | Thấp — đi qua toà | L1 | `LichSuThanhToanController.java:26` |
| 30 | `POST /api/thanh-toan/{thanhToanId}/doi-ung` | CHU, QL | Toà của khoản thu gốc | Thấp — đi qua toà | L1 | `ThanhToanController.java:36` |
| 31 | `GET /api/thanh-toan/{thanhToanId}/bien-lai-pdf` | CHU, QL, NGUOI_THUE | Toà / nguoiThueId (HoaDonPdfService:195-205) | Thấp — đi qua toà | L1 | `ThanhToanController.java:54` |
| 32 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/hoa-don/{hoaDonId}/thay-the` | CHU | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ThayTheHoaDonController.java:27` |
| 33 | `GET /api/canh-bao-tieu-thu` | Đã đăng nhập (không kiểm vai) | Toà nếu có; còn lại SQL nhúng (CanhBaoTieuThuRepository:43) | Thấp (vai khác nhận rỗng) | L1; thêm kiểm vai CHU/QL | `CanhBaoTieuThuController.java:27` |
| 34 | `POST /api/canh-bao-tieu-thu/{id}/trang-thai` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) / SQL | Thấp — đi qua toà | L1 | `CanhBaoTieuThuController.java:40` |
| 35 | `GET /api/dashboard/chu` | CHU | Toà nếu có toaNhaId; còn lại SQL nhúng PHAN_QUYEN_TOA (DashboardChuRepository:41,151,234,348,402,532,581,613) | Thấp — đi qua toà | L1 | `DashboardChuController.java:20` |
| 36 | `GET /api/dashboard/quan-ly` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) / SQL | Thấp — đi qua toà | L1 | `DashboardQuanLyController.java:20` |
| 37 | `GET /api/cong-to-dung-chung` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (theo toà hoặc kỳ→toà) | Thấp — đi qua toà | L1 | `DiemDoDungChungController.java:20` |
| 38 | `GET /api/cong-to-dung-chung/chi-so` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (theo toà hoặc kỳ→toà) | Thấp — đi qua toà | L1 | `DiemDoDungChungController.java:29` |
| 39 | `POST /api/cong-to-dung-chung/ghi-chi-so` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (theo toà hoặc kỳ→toà) | Thấp — đi qua toà | L1 | `DiemDoDungChungController.java:38` |
| 40 | `GET /api/cong-to-dung-chung/doi-soat` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) (theo toà hoặc kỳ→toà) | Thấp — đi qua toà | L1 | `DiemDoDungChungController.java:47` |
| 41 | `GET /api/health` | Công khai | — | Không | — | `HealthController.java:28` |
| 42 | `GET /api/hop-dong` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:63` |
| 43 | `POST /api/hop-dong` | CHU, QL | Toà của phòng; KHÔNG kiểm người thuê (HopDongService:457) | LỖ HỔNG H5: gắn hồ sơ người thuê bất kỳ (id tuần tự) vào hợp đồng của mình → đọc/sửa PII | Kiểm nguoi_thue.to_chuc_id = toà.to_chuc_id + trigger HOP_DONG | `HopDongController.java:80` |
| 44 | `GET /api/hop-dong/{hopDongId}` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:93` |
| 45 | `POST /api/hop-dong/{hopDongId}/nhan-coc` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:105` |
| 46 | `POST /api/hop-dong/{hopDongId}/kich-hoat` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:117` |
| 47 | `POST /api/hop-dong/{hopDongId}/thanh-ly` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:129` |
| 48 | `POST /api/hop-dong/{hopDongId}/hoa-don-quyet-toan/{hoaDonId}/thanh-toan` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:135` |
| 49 | `POST /api/hop-dong/{hopDongId}/gia-han` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:151` |
| 50 | `GET /api/hop-dong/{hopDongId}/ho-so` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:220` |
| 51 | `PUT /api/hop-dong/{hopDongId}/ho-so/draft` | CHU, QL | Toà của hợp đồng | MỚI: ghi đè hàng NGUOI_THUE dùng chung (HopDongService:983) | Hết khi NGUOI_THUE thuộc 1 tổ chức (L1) | `HopDongController.java:225` |
| 52 | `POST /api/hop-dong/{hopDongId}/ho-so/chot` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:234` |
| 53 | `POST /api/hop-dong/{hopDongId}/ho-so/ghi-nhan-ky` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:243` |
| 54 | `POST /api/hop-dong/{hopDongId}/ho-so/mo-lai-draft` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:252` |
| 55 | `GET /api/hop-dong/{hopDongId}/phu-luc` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:263` |
| 56 | `POST /api/hop-dong/{hopDongId}/phu-luc` | CHU, QL | Toà của hợp đồng (HopDongService.layHopDongTrongPhamVi:429) | Thấp — đi qua toà | L1 | `HopDongController.java:268` |
| 57 | `GET /api/hop-dong/{hopDongId}/xuat-pdf` | CHU, QL, NGUOI_THUE | Toà (nhân viên) / nguoiThueId (người thuê) | Thấp — đi qua toà | L1 | `HopDongPdfController.java:20` |
| 58 | `GET /api/hop-dong/{hopDongId}/nguoi-o-cung` | CHU, QL (+NGUOI_THUE với tao) | Toà của hợp đồng + người ở cùng thuộc hợp đồng | Thấp — đi qua toà | L1 | `NguoiOCungController.java:37` |
| 59 | `POST /api/hop-dong/{hopDongId}/nguoi-o-cung` | CHU, QL, NGUOI_THUE của hợp đồng | Toà/hợp đồng; KHÔNG kiểm người được thêm (NguoiOCungService:98) | LỖ HỔNG H6: gắn hồ sơ người thuê bất kỳ làm người ở cùng | Kiểm cùng tổ chức + trigger NGUOI_O_CUNG | `NguoiOCungController.java:43` |
| 60 | `PUT /api/hop-dong/{hopDongId}/nguoi-o-cung/{id}/duyet` | CHU, QL (+NGUOI_THUE với tao) | Toà của hợp đồng + người ở cùng thuộc hợp đồng | Thấp — đi qua toà | L1 | `NguoiOCungController.java:54` |
| 61 | `PUT /api/hop-dong/{hopDongId}/nguoi-o-cung/{id}/tu-choi` | CHU, QL (+NGUOI_THUE với tao) | Toà của hợp đồng + người ở cùng thuộc hợp đồng | Thấp — đi qua toà | L1 | `NguoiOCungController.java:63` |
| 62 | `PUT /api/hop-dong/{hopDongId}/nguoi-o-cung/{id}/roi-phong` | CHU, QL (+NGUOI_THUE với tao) | Toà của hợp đồng + người ở cùng thuộc hợp đồng | Thấp — đi qua toà | L1 | `NguoiOCungController.java:74` |
| 63 | `POST /api/hop-dong/{hopDongId}/nguoi-o-cung/{id}/kich-hoat-tai-khoan` | CHU, QL | Toà của hợp đồng | MỚI H9: báo "SĐT đã liên kết tài khoản khác" theo SĐT toàn hệ thống (NguoiOCungService:293-298); tạo tài khoản mật khẩu ngẫu nhiên không ai biết | L2: thay bằng mã tham gia / mời bằng email | `NguoiOCungController.java:86` |
| 64 | `GET /api/hop-dong/{hopDongId}/nguoi-o-cung/so-luong` | CHU, QL (+NGUOI_THUE với tao) | Toà của hợp đồng + người ở cùng thuộc hợp đồng | Thấp — đi qua toà | L1 | `NguoiOCungController.java:96` |
| 65 | `GET /api/nguoi-dung` | QTHT | Vai | MỚI H13: QTHT xem mọi người dùng mọi tổ chức (QuanLyNguoiDungService:48) | Bỏ; thay bằng Thành viên (CHU, cùng tổ chức) + /api/nen-tang | `QuanLyNguoiDungController.java:39` |
| 66 | `GET /api/nguoi-dung/vai-tro` | QTHT | Vai | Không | Giữ cho Thành viên (lọc vai được mời) | `QuanLyNguoiDungController.java:50` |
| 67 | `GET /api/nguoi-dung/{nguoiDungId}` | QTHT | Vai | MỚI H13 | Như trên | `QuanLyNguoiDungController.java:62` |
| 68 | `POST /api/nguoi-dung` | QTHT | Vai; SĐT unique toàn cục (:72) | MỚI H13: gán toà bất kỳ cho người bất kỳ (:95) | Thành viên: CHU phát mã / mời bằng email, toà phải cùng tổ chức (FK kép PHAN_QUYEN_TOA) | `QuanLyNguoiDungController.java:74` |
| 69 | `PUT /api/nguoi-dung/{nguoiDungId}` | QTHT | Vai | MỚI H13 (:128) | Như trên | `QuanLyNguoiDungController.java:91` |
| 70 | `POST /api/nguoi-dung/{nguoiDungId}/khoa` | QTHT | Vai | MỚI: QTHT khoá người dùng nghiệp vụ | Thành viên (CHU) khoá; QTHT khoá cả tổ chức | `QuanLyNguoiDungController.java:107` |
| 71 | `GET /api/anh/{anhId}/lien-ket` | Theo loại ảnh | Toà / người thuê / thợ / người nhận thông báo (AnhDinhKemService:240-295) | Kế thừa H4 với ảnh hồ sơ người thuê | Sửa H4 | `AnhDinhKemController.java:22` |
| 72 | `GET /api/anh/{anhId}/xem` | Có chữ ký (bỏ qua Bearer, AuthInterceptor:38-42) | HMAC anhId:hạn ≤15 phút; ảnh thông báo chung kiểm thêm người nhận | Thấp | — | `AnhDinhKemController.java:25` |
| 73 | `GET /api/toa-nha/{toaNhaId}/cu-tru` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1; sau L1 NGUOI_THUE thuộc tổ chức nên UPDATE ở :68 an toàn | `CuTruController.java:52` |
| 74 | `PUT /api/toa-nha/{toaNhaId}/cu-tru/{nguoiThueId}` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1; sau L1 NGUOI_THUE thuộc tổ chức nên UPDATE ở :68 an toàn | `CuTruController.java:58` |
| 75 | `GET /api/toa-nha/{toaNhaId}/cu-tru/xuat-danh-sach` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1; sau L1 NGUOI_THUE thuộc tổ chức nên UPDATE ở :68 an toàn | `CuTruController.java:73` |
| 76 | `GET /api/nguoi-thue/{nguoiThueId}/ghi-chu` | CHU, QL | coNguoiThueTrongPhamVi | LỖ HỔNG kế thừa H4 | Sửa H4 | `GhiChuLienHeController.java:42` |
| 77 | `POST /api/nguoi-thue/{nguoiThueId}/ghi-chu` | CHU, QL | coNguoiThueTrongPhamVi | LỖ HỔNG kế thừa H4 | Sửa H4 | `GhiChuLienHeController.java:56` |
| 78 | `GET /api/nguoi-thue` | CHU, QL | SQL: có hợp đồng ở toà được phân quyền HOẶC chưa có hợp đồng nào (NguoiThueRepository:190) | LỖ HỔNG H4: hồ sơ chưa có hợp đồng hiện cho mọi CHU/QL | L1: lọc to_chuc_id; bỏ nhánh NOT EXISTS | `NguoiThueController.java:45` |
| 79 | `POST /api/nguoi-thue` | CHU, QL | Chỉ vai; hồ sơ không gắn toà/tổ chức (NguoiThueService:40); cảnh báo trùng CCCD toàn hệ thống (:130) | LỖ HỔNG H4+H8: hồ sơ mồ côi; dò CCCD của tổ chức khác | Gắn to_chuc_id; cảnh báo trùng chỉ trong tổ chức | `NguoiThueController.java:60` |
| 80 | `GET /api/nguoi-thue/{nguoiThueId}` | CHU, QL | coNguoiThueTrongPhamVi (NguoiThueRepository:137) | LỖ HỔNG H4: đọc PII (CCCD, ngày sinh) hồ sơ chưa có hợp đồng | Như trên | `NguoiThueController.java:74` |
| 81 | `PUT /api/nguoi-thue/{nguoiThueId}` | CHU, QL | coNguoiThueTrongPhamVi | LỖ HỔNG H4: sửa hồ sơ người khác | Như trên | `NguoiThueController.java:87` |
| 82 | `POST /api/nguoi-thue/{nguoiThueId}/anh` | CHU, QL | coNguoiThueTrongPhamVi (AnhDinhKemService:88) | LỖ HỔNG H4 | Như trên | `NguoiThueController.java:97` |
| 83 | `GET /api/nhat-ky-thao-tac` | QTHT, CHU | CHU: SQL nhúng PHAN_QUYEN_TOA (:40-46); QTHT: không lọc | MỚI H11: QTHT đọc nhật ký nghiệp vụ mọi tổ chức (:32) | QTHT chỉ xem nhật ký nền tảng (to_chuc_id NULL); CHU lọc theo tổ chức | `NhatKyThaoTacController.java:26` |
| 84 | `GET /api/cong/hoa-don-moi-nhat` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:42` |
| 85 | `GET /api/cong/hoa-don` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:57` |
| 86 | `GET /api/cong/tieu-thu` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:70` |
| 87 | `GET /api/cong/hoa-don/{hoaDonId}` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:86` |
| 88 | `GET /api/cong/hop-dong` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:98` |
| 89 | `GET /api/cong/hop-dong/{hopDongId}` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:110` |
| 90 | `GET /api/cong/thanh-toan` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:116` |
| 91 | `POST /api/cong/hoa-don/{hoaDonId}/bao-da-chuyen` | NGUOI_THUE | Đối tượng: nguoiThueId của tài khoản | Thấp — theo chủ sở hữu | L1 (NGUOI_THUE.to_chuc_id) | `CongNguoiThueController.java:122` |
| 92 | `GET /api/lich-hen` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) / SQL (PublicPortalRepository:262,292) | Thấp — đi qua toà | L1 | `LichHenQuanLyController.java:18` |
| 93 | `PATCH /api/lich-hen/{id}/trang-thai` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) / SQL (PublicPortalRepository:262,292) | Thấp — đi qua toà | L1 | `LichHenQuanLyController.java:23` |
| 94 | `GET /api/public/toa-nha` | Công khai | — | MỚI H14: liệt kê toà của mọi tổ chức, không có cờ đăng; mỗi lượt GET đồng bộ trạng thái phòng mọi toà (PublicPortalService:127-134) | Chỉ toà dang_cong_khai + tổ chức HOẠT ĐỘNG; bỏ ghi trong GET | `PublicPortalController.java:20` |
| 95 | `GET /api/public/phong` | Công khai | — | MỚI H14 (PublicPortalRepository:49-55) | Như trên | `PublicPortalController.java:25` |
| 96 | `GET /api/public/phong/{id}` | Công khai | — | MỚI H14 | Như trên | `PublicPortalController.java:37` |
| 97 | `POST /api/public/dat-lich-hen` | Công khai | Kiểm dữ liệu; không giới hạn tần suất | MỚI H15: spam lịch hẹn vào bất kỳ tổ chức | Rate limit IP + captcha tuỳ chọn; chỉ toà đang đăng | `PublicPortalController.java:44` |
| 98 | `GET /api/bao-cao/tong-quan/xuat-excel` | CHU | Gọi lại service báo cáo: toà + SQL nhúng PHAN_QUYEN_TOA | Thấp — đi qua toà | L1 | `BaoCaoExcelController.java:38` |
| 99 | `GET /api/bao-cao/cong-no/xuat-excel` | CHU | Gọi lại service báo cáo: toà + SQL nhúng PHAN_QUYEN_TOA | Thấp — đi qua toà | L1 | `BaoCaoExcelController.java:53` |
| 100 | `GET /api/bao-cao/tieu-thu/xuat-excel` | CHU | Gọi lại service báo cáo: toà + SQL nhúng PHAN_QUYEN_TOA | Thấp — đi qua toà | L1 | `BaoCaoExcelController.java:63` |
| 101 | `GET /api/bao-cao/chi-phi-bao-tri/xuat-excel` | CHU | Gọi lại service báo cáo: toà + SQL nhúng PHAN_QUYEN_TOA | Thấp — đi qua toà | L1 | `BaoCaoExcelController.java:75` |
| 102 | `GET /api/bao-cao/chi-phi-bao-tri` | CHU | Toà nếu có (ChiPhiBaoTriBaoCaoService:127-138) + SQL nhúng (ChiPhiBaoTriBaoCaoRepository:54) | Thấp — đi qua toà | L1 | `ChiPhiBaoTriBaoCaoController.java:22` |
| 103 | `GET /api/bao-cao/cong-no` | CHU | Toà + SQL nhúng (CongNoBaoCaoRepository:46) | Thấp — đi qua toà | L1 | `CongNoBaoCaoController.java:24` |
| 104 | `GET /api/bao-cao/cong-no/hoa-don/{hoaDonId}` | CHU | Toà của hoá đơn (HoaDonChiTietService:100-112) | Thấp — đi qua toà | L1 | `CongNoBaoCaoController.java:34` |
| 105 | `GET /api/bao-cao/tieu-thu` | CHU | Toà/phòng/kỳ → toà + SQL nhúng (TieuThuBaoCaoRepository:31) | Thấp — đi qua toà | L1 | `TieuThuBaoCaoController.java:22` |
| 106 | `GET /api/bao-cao/tong-quan` | CHU | Toà + SQL nhúng (TongQuanBaoCaoRepository:40,123,152) | Thấp — đi qua toà | L1 | `TongQuanBaoCaoController.java:22` |
| 107 | `GET /api/cong/yeu-cau-sua-chua` | NGUOI_THUE | Đối tượng: nguoiThueId | Thấp — theo chủ sở hữu | L1 | `CongSuaChuaController.java:16` |
| 108 | `GET /api/yeu-cau-sua-chua/tho` | CHU, QL | Kiểm toà, nhưng trả MỌI thợ toàn hệ thống (:21) | MỚI H3: lộ họ tên + SĐT thợ của tổ chức khác | Lọc to_chuc_id của người gọi | `DanhSachThoController.java:18` |
| 109 | `GET /api/yeu-cau-sua-chua/{id}/bao-gia` | Mọi người đã đăng nhập | KHÔNG GÌ (:33-35) | LỖ HỔNG H1: ai đăng nhập cũng đọc báo giá của mọi yêu cầu (id tuần tự) | Kiểm toà của yêu cầu (như duyetBaoGia) hoặc thợ được phân công | `QuanLyBaoGiaController.java:32` |
| 110 | `GET /api/yeu-cau-sua-chua/{id}/thanh-toan-tho` | Mọi người đã đăng nhập | KHÔNG GÌ (:38-40) | LỖ HỔNG H2: đọc khoản trả thợ của mọi yêu cầu | Như H1 | `QuanLyBaoGiaController.java:37` |
| 111 | `POST /api/yeu-cau-sua-chua/{id}/bao-gia/{baoGiaId}/duyet` | CHU, QL | Toà của yêu cầu (ThoDashboardService:535,559,578,641) | Thấp — đi qua toà | L1 | `QuanLyBaoGiaController.java:42` |
| 112 | `POST /api/yeu-cau-sua-chua/{id}/bao-gia/{baoGiaId}/tu-choi` | CHU, QL | Toà của yêu cầu (ThoDashboardService:535,559,578,641) | Thấp — đi qua toà | L1 | `QuanLyBaoGiaController.java:52` |
| 113 | `POST /api/yeu-cau-sua-chua/{id}/thanh-toan-tho` | CHU, QL | Toà của yêu cầu (ThoDashboardService:535,559,578,641) | Thấp — đi qua toà | L1 | `QuanLyBaoGiaController.java:63` |
| 114 | `GET /api/yeu-cau-sua-chua/{id}/chung-tu-thanh-toan` | CHU, QL, THO được phân công | Toà / nguoi_xu_ly_id (ThoDashboardService:636-642) | Thấp — đi qua toà | L1 | `QuanLyBaoGiaController.java:72` |
| 115 | `GET /api/tho/tong-quan` | THO | Đối tượng: yêu cầu có nguoi_xu_ly_id = mình (ThoDashboardService:693) | Thấp — theo người được phân công | L1 + H10 | `ThoDashboardController.java:26` |
| 116 | `GET /api/tho/cong-viec` | THO | Đối tượng: yêu cầu có nguoi_xu_ly_id = mình (ThoDashboardService:693) | Thấp — theo người được phân công | L1 + H10 | `ThoDashboardController.java:36` |
| 117 | `GET /api/tho/cong-viec/{id}` | THO | Đối tượng: yêu cầu có nguoi_xu_ly_id = mình (ThoDashboardService:693) | Thấp — theo người được phân công | L1 + H10 | `ThoDashboardController.java:52` |
| 118 | `POST /api/tho/cong-viec/{id}/khao-sat` | THO | Đối tượng: yêu cầu có nguoi_xu_ly_id = mình (ThoDashboardService:693) | Thấp — theo người được phân công | L1 + H10 | `ThoDashboardController.java:57` |
| 119 | `POST /api/tho/cong-viec/{id}/bao-gia` | THO | Đối tượng: yêu cầu có nguoi_xu_ly_id = mình (ThoDashboardService:693) | Thấp — theo người được phân công | L1 + H10 | `ThoDashboardController.java:67` |
| 120 | `POST /api/tho/cong-viec/{id}/bao-gia/{baoGiaId}/gui-duyet` | THO | Đối tượng: yêu cầu có nguoi_xu_ly_id = mình (ThoDashboardService:693) | Thấp — theo người được phân công | L1 + H10 | `ThoDashboardController.java:77` |
| 121 | `POST /api/tho/cong-viec/{id}/bao-xong` | THO | Đối tượng: yêu cầu có nguoi_xu_ly_id = mình (ThoDashboardService:693) | Thấp — theo người được phân công | L1 + H10 | `ThoDashboardController.java:86` |
| 122 | `GET /api/tho/chung-tu/{id}` | THO được phân công, CHU, QL | nguoi_xu_ly_id / toà | Thấp — đi qua toà | L1 | `ThoDashboardController.java:96` |
| 123 | `GET /api/tho/viec-cua-toi` | THO | Đối tượng: nguoi_xu_ly_id | Thấp — theo người được phân công | L1 + H10 | `ThoSuaChuaController.java:22` |
| 124 | `GET /api/yeu-cau-sua-chua` | CHU, QL (+THO/NGUOI_THUE ở thao tác của họ) | Toà của yêu cầu / người xử lý / người thuê | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:34` |
| 125 | `GET /api/yeu-cau-sua-chua/lich-su` | CHU, QL (+THO/NGUOI_THUE ở thao tác của họ) | Toà của yêu cầu / người xử lý / người thuê | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:48` |
| 126 | `GET /api/yeu-cau-sua-chua/{yeuCauId}` | CHU, QL, THO được phân công, NGUOI_THUE | kiemTraQuyenXem (YeuCauSuaChuaService:427-443) | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:63` |
| 127 | `POST /api/yeu-cau-sua-chua` | CHU, QL, NGUOI_THUE | Toà (nhân viên) / hợp đồng hiệu lực (người thuê) (YeuCauSuaChuaService:572-585) | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:69` |
| 128 | `POST /api/yeu-cau-sua-chua/{yeuCauId}/tiep-nhan` | CHU, QL (+THO/NGUOI_THUE ở thao tác của họ) | Toà của yêu cầu / người xử lý / người thuê | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:89` |
| 129 | `POST /api/yeu-cau-sua-chua/{yeuCauId}/phan-cong` | CHU, QL | Toà của yêu cầu; thợ chỉ kiểm vai THO + hoạt động (YeuCauSuaChuaService:234-238) | MỚI H10: phân công thợ của tổ chức khác → thợ đó thấy địa chỉ, SĐT người thuê | Thợ phải cùng tổ chức | `YeuCauSuaChuaController.java:95` |
| 130 | `POST /api/yeu-cau-sua-chua/{yeuCauId}/bat-dau-xu-ly (+ /xu-ly)` | THO được phân công | nguoi_xu_ly_id (YeuCauSuaChuaService:446-450) | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:107` |
| 131 | `POST /api/yeu-cau-sua-chua/{yeuCauId}/hoan-thanh` | THO được phân công | nguoi_xu_ly_id | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:113` |
| 132 | `POST /api/yeu-cau-sua-chua/{yeuCauId}/xac-nhan-dong` | QL, NGUOI_THUE | Toà / người thuê của yêu cầu (YeuCauSuaChuaService:453-465) | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:119` |
| 133 | `POST /api/yeu-cau-sua-chua/{yeuCauId}/huy` | CHU, QL (+THO/NGUOI_THUE ở thao tác của họ) | Toà của yêu cầu / người xử lý / người thuê | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:125` |
| 134 | `PUT /api/yeu-cau-sua-chua/{yeuCauId}/chi-phi` | CHU, QL (+THO/NGUOI_THUE ở thao tác của họ) | Toà của yêu cầu / người xử lý / người thuê | Thấp — đi qua toà | L1 | `YeuCauSuaChuaController.java:139` |
| 135 | `GET /api/phong/{phongId}/tai-san` | CHU, QL (+NGUOI_THUE xem) | Toà (TaiSanService:33,57,83,96,120) / hợp đồng của người thuê | Thấp — đi qua toà | L1 | `TaiSanController.java:26` |
| 136 | `POST /api/phong/{phongId}/tai-san` | CHU, QL (+NGUOI_THUE xem) | Toà (TaiSanService:33,57,83,96,120) / hợp đồng của người thuê | Thấp — đi qua toà | L1 | `TaiSanController.java:34` |
| 137 | `DELETE /api/tai-san/{id}` | CHU, QL (+NGUOI_THUE xem) | Toà (TaiSanService:33,57,83,96,120) / hợp đồng của người thuê | Thấp — đi qua toà | L1 | `TaiSanController.java:48` |
| 138 | `GET /api/hop-dong/{hopDongId}/bien-ban-tai-san` | CHU, QL (+NGUOI_THUE xem) | Toà (TaiSanService:33,57,83,96,120) / hợp đồng của người thuê | Thấp — đi qua toà | L1 | `TaiSanController.java:60` |
| 139 | `POST /api/hop-dong/{hopDongId}/bien-ban-tai-san` | CHU, QL (+NGUOI_THUE xem) | Toà (TaiSanService:33,57,83,96,120) / hợp đồng của người thuê | Thấp — đi qua toà | L1 | `TaiSanController.java:68` |
| 140 | `GET /api/toa-nha/{toaNhaId}/bang-viec` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `BangViecVanHanhController.java:28` |
| 141 | `GET /api/thong-bao` | Mọi vai trừ QTHT | Đối tượng: người nhận = mình | Thấp — theo người nhận | L1 | `ThongBaoController.java:33` |
| 142 | `GET /api/thong-bao/luu-tru` | Mọi vai trừ QTHT | Đối tượng: người nhận = mình | Thấp — theo người nhận | L1 | `ThongBaoController.java:39` |
| 143 | `GET /api/thong-bao/{thongBaoThamChieu}` | Mọi vai trừ QTHT | Đối tượng: người nhận = mình | Thấp — theo người nhận | L1 | `ThongBaoController.java:45` |
| 144 | `POST /api/thong-bao/{thongBaoThamChieu}/da-doc` | Mọi vai trừ QTHT | Đối tượng: người nhận = mình | Thấp — theo người nhận | L1 | `ThongBaoController.java:51` |
| 145 | `POST /api/thong-bao/chung/xem-truoc` | Mọi vai trừ QTHT | Đối tượng: người nhận = mình | Thấp — theo người nhận | L1 | `ThongBaoController.java:57` |
| 146 | `POST /api/thong-bao/chung` | Mọi vai trừ QTHT | Đối tượng: người nhận = mình | Thấp — theo người nhận | L1 | `ThongBaoController.java:63` |
| 147 | `POST /api/thong-bao/chung` | Mọi vai trừ QTHT | Đối tượng: người nhận = mình | Thấp — theo người nhận | L1 | `ThongBaoController.java:73` |
| 148 | `GET /api/dich-vu/{dichVuId}/bang-gia` | CHU (ghi), CHU+QL (đọc) | Toà của dịch vụ (DanhMucDichVuService:63-86) | Thấp — đi qua toà | L1 | `BangGiaController.java:35` |
| 149 | `GET /api/dich-vu/{dichVuId}/bang-gia` | CHU (ghi), CHU+QL (đọc) | Toà của dịch vụ (DanhMucDichVuService:63-86) | Thấp — đi qua toà | L1 | `BangGiaController.java:48` |
| 150 | `POST /api/dich-vu/{dichVuId}/bang-gia` | CHU (ghi), CHU+QL (đọc) | Toà của dịch vụ (DanhMucDichVuService:63-86) | Thấp — đi qua toà | L1 | `BangGiaController.java:65` |
| 151 | `GET /api/dich-vu/{dichVuId}/bac-thang` | CHU (ghi), CHU+QL (đọc) | Toà của dịch vụ (DanhMucDichVuService:63-86) | Thấp — đi qua toà | L1 | `BangGiaController.java:82` |
| 152 | `GET /api/dich-vu/{dichVuId}/bac-thang` | CHU (ghi), CHU+QL (đọc) | Toà của dịch vụ (DanhMucDichVuService:63-86) | Thấp — đi qua toà | L1 | `BangGiaController.java:95` |
| 153 | `POST /api/dich-vu/{dichVuId}/bac-thang` | CHU (ghi), CHU+QL (đọc) | Toà của dịch vụ (DanhMucDichVuService:63-86) | Thấp — đi qua toà | L1 | `BangGiaController.java:112` |
| 154 | `GET /api/phong/{phongId}/bang-gia-dich-vu` | Mọi vai có PHAN_QUYEN_TOA | layToaNhaNeuNguoiDungDuocXem (BangGiaDichVuService:323) | Thấp — đi qua toà | L1 | `BangGiaPhongController.java:27` |
| 155 | `POST /api/phong/{phongId}/dich-vu/{dichVuId}/bang-gia` | CHU, QL | Toà của phòng + dịch vụ cùng toà (BangGiaDichVuService:398-404) | Thấp — đi qua toà | L1 | `BangGiaPhongController.java:35` |
| 156 | `DELETE /api/phong/{phongId}/bang-gia/{bangGiaPhongId}` | CHU, QL | Toà của phongId, KHÔNG kiểm bangGiaPhongId thuộc phòng (BangGiaDichVuService:446 → BangGiaPhongRepository:72) | LỖ HỔNG H7: xoá đơn giá phòng của toà/tổ chức khác | DELETE ... WHERE id=? AND phong_id=? | `BangGiaPhongController.java:46` |
| 157 | `GET /api/toa-nha/{toaNhaId}/ben-a` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `CauHinhBenAController.java:22` |
| 158 | `PUT /api/toa-nha/{toaNhaId}/ben-a` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `CauHinhBenAController.java:31` |
| 159 | `GET /api/toa-nha/{toaNhaId}/mau-hop-dong` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `MauHopDongController.java:24` |
| 160 | `GET /api/toa-nha/{toaNhaId}/mau-hop-dong/published` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `MauHopDongController.java:33` |
| 161 | `GET /api/toa-nha/{toaNhaId}/mau-hop-dong/chuan` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `MauHopDongController.java:42` |
| 162 | `POST /api/toa-nha/{toaNhaId}/mau-hop-dong` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `MauHopDongController.java:60` |
| 163 | `GET /api/toa-nha` | QTHT, CHU, QL | QTHT: mọi toà (ToaNhaRepository:20-25); khác: SQL PHAN_QUYEN_TOA | MỚI H12: QTHT xem toà mọi tổ chức | Bỏ nhánh QTHT | `ToaNhaController.java:55` |
| 164 | `GET /api/toa-nha/{toaNhaId}` | CHU, QL, THO (nếu có quyền toà) | layToaNhaNeuNguoiDungDuocXem; QTHT bị chặn | Thấp — đi qua toà | L1 | `ToaNhaController.java:71` |
| 165 | `POST /api/toa-nha` | CHU | Vai; mã toà unique toàn cục (ToaNhaRepository:52) | MỚI: toà tạo ra không thuộc tổ chức; "mã toà đã tồn tại" lộ mã của tổ chức khác | Gắn to_chuc_id; unique (to_chuc_id, ma_toa) | `ToaNhaController.java:86` |
| 166 | `PUT /api/toa-nha/{toaNhaId}` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:103` |
| 167 | `GET /api/toa-nha/{toaNhaId}/phong` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:120` |
| 168 | `POST /api/toa-nha/{toaNhaId}/phong` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:137` |
| 169 | `POST /api/toa-nha/{toaNhaId}/phong/hang-loat/xem-truoc` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:155` |
| 170 | `POST /api/toa-nha/{toaNhaId}/phong/hang-loat` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:172` |
| 171 | `POST /api/toa-nha/{toaNhaId}/phong/tinh-lai-trang-thai` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:191` |
| 172 | `PUT /api/toa-nha/{toaNhaId}/phong/{phongId}/ngung-cho-thue` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:202` |
| 173 | `GET /api/toa-nha/{toaNhaId}/dich-vu` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:224` |
| 174 | `POST /api/toa-nha/{toaNhaId}/dich-vu` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:237` |
| 175 | `PUT /api/toa-nha/{toaNhaId}/dich-vu/{dichVuId}` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:256` |
| 176 | `PUT /api/toa-nha/{toaNhaId}/dich-vu/{dichVuId}/trang-thai` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:275` |
| 177 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:292` |
| 178 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:308` |
| 179 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/thieu-chi-so` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:326` |
| 180 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/chot` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:343` |
| 181 | `GET /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/chi-so` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:365` |
| 182 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/chi-so` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:387` |
| 183 | `POST /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/chi-so (multipart, kèm ảnh)` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:421` |
| 184 | `PUT /api/toa-nha/{toaNhaId}/ky-thanh-toan/{kyId}/chi-so` | CHU, QL | Toà (PhanQuyenToaService → PHAN_QUYEN_TOA) | Thấp — đi qua toà | L1 | `ToaNhaController.java:461` |

## 9. Giới hạn của lần rà

- Đọc code, chưa chạy thử khai thác; con số H1–H8 là suy từ code, sẽ thành test đỏ ở S1 trước khi sửa.
- Frontend chỉ đếm tên MiniApart và tuyến, chưa rà quyền phía client (không cần: backend là nơi chặn).
- Seeder (`PresentationDemoSeeder`, `DemoDataSeeder`, `ThoBatchDemoSeeder`) chỉ rà phần ghi `PHAN_QUYEN_TOA`/`NGUOI_DUNG`, không rà nội dung dữ liệu.
