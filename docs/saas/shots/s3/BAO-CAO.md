# BÁO CÁO S3 — mã tham gia, thành viên, QTHT nền tảng, quét tách tổ chức sâu

Nhánh `saas/s3-thanh-vien`. Commit: 55634a7 (S3 chính, V67), 7dd57dc (H9), e34e8df (rate limit đặt lịch), + commit (b) bên dưới.

## Việc đã làm
- **Chính (55634a7, V67)**: mã tham gia (`/api/ma-tham-gia`), thành viên (mời bằng email, nhận/từ chối lời mời, duyệt, khoá/mở khoá, đổi toà, cấp lại mật khẩu), QTHT nền tảng (`/api/nen-tang/*`); gỡ màn quản lý người dùng QTHT cũ (`/api/nguoi-dung*`).
- **H9 (7dd57dc)**: nhập mã không báo 409 theo SĐT toàn hệ thống; test endpoint kích hoạt đã gỡ.
- **(a) e34e8df**: rate limit 10/giờ/IP cho `POST /api/public/dat-lich-hen` (cơ chế RateLimit của S2).
- **(b) quét tách tổ chức sâu**: `TachToChucIntegrationTest` gọi MỌI endpoint nghiệp vụ (186 handler) bằng 8 danh tính × 2 chiều (2976 request) lên id của tổ chức kia, với fixture thật (`HaiToChucFixture`: tài sản, ảnh, thanh toán, báo giá, cảnh báo, lịch hẹn, người ở cùng, PCCC, bảng giá, điểm đo, mã tham gia…) và thân yêu cầu hợp lệ (`tach-to-chuc/bodies.txt`, kể cả multipart). Khẳng định: không 2xx trên id tổ chức kia, không lộ marker, endpoint ghi chặn ở tầng quyền (403/404, không dừng ở 400/409), checksum dữ liệu không đổi. Kết quả: **97/97 endpoint ghi bị chặn ở tầng quyền**.

## Endpoint mới (S3)
`GET/POST /api/ma-tham-gia`, `POST /api/ma-tham-gia/{id}/thu-hoi`; `GET /api/thanh-vien`, `POST /api/thanh-vien/moi`, `/{id}/duyet|tu-choi|khoa|mo-khoa|cap-lai-mat-khau`, `PUT /{id}/toa-nha`; `GET /api/nen-tang/to-chuc`, `POST .../{id}/khoa|mo-khoa`, `GET /api/nen-tang/so-lieu`; `POST /api/tham-gia/xem`, `POST /api/tham-gia`; `POST /api/tai-khoan/loi-moi/{id}/nhan|tu-choi`. Gỡ: 5 endpoint `/api/nguoi-dung*`.

## Lỗ mới tìm thấy
- **H19 (thật, đã vá)**: `POST /api/thanh-toan/{thanhToanId}/doi-ung` — chỉ kiểm quyền toà với QUAN_LY, nên CHU của tổ chức B lập được bút toán đối ứng (201) lên thanh toán của tổ chức A (quét báo 3 phản hồi 2xx). Vá ở `ThanhToanService.ghiNhanDoiUng`: thêm `PhanQuyenToaService.kiemTraCungToChuc` theo `hoa_don.to_chuc_id` (repo trả thêm `toChucId`); CHU không có dòng PHAN_QUYEN_TOA nên không dùng được kiểm quyền toà. Test riêng `h19_chuToChucKhacKhongLapDuocButToanDoiUng` (404, không thêm dòng THANH_TOAN).
- Các lỗi khác chỉ là fixture/thân sai (hop-dong thiếu `dichVuApDung` & tiền phải là chuỗi, giao-dich-coc, thông báo chung cần `Idempotency-Key`) — đã sửa fixture.

## Test trước/sau
- Trước (S1 gộp): 791 test xanh, 7 skip.
- Sau: 836 test, 7 skip; 3 đỏ đều là `DemoDataSeederIntegrationTest` test4/5/6 — **đỏ sẵn ở HEAD e34e8df** (đã xác nhận bằng stash), không do lô này (chưa điều tra nguyên nhân).
- Một test của lô khác (`CongKhaiPhongIntegrationTest` ảnh phòng) từng đỏ do fixture mới thêm 1 ảnh phòng — đã sửa (xoá ảnh fixture đầu test).

## Chưa làm / lưu ý
- Quét không đo được lỗ trên endpoint ĐỌC ngoài việc "không 2xx + không lộ marker" (đã có từ lô trước).
- Frontend không thuộc phần (b).
