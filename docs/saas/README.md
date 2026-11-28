# Ardo — hồ sơ duyệt (1 trang)

Chủ tịch đọc trang này là đủ để duyệt; chi tiết nằm ở 3 file bên dưới.

| File | Nội dung |
|---|---|
| [01-ra-soat-tach-du-lieu.md](01-ra-soat-tach-du-lieu.md) | Rà soát 184 endpoint / 47 controller, lỗ hổng, bảng dữ liệu → tổ chức |
| [02-spec.md](02-spec.md) | Spec: mô hình dữ liệu, cơ chế chặn, luồng tài khoản, Nhân sự, QTHT, gói, cổng công khai, email, bảo mật, ngoài phạm vi |
| [03-plan-thi-cong.md](03-plan-thi-cong.md) + [briefs/](briefs/) | 9 lô S1–S9, mỗi lô một brief giao thẳng cho Sonnet |

## Kết quả rà soát
- Code hiện tại đã gom mọi dữ liệu nghiệp vụ về **toà**, và quyền vào toà kiểm ở một chỗ. 147/184 endpoint tự đúng theo tổ chức chỉ cần gắn tổ chức vào toà và người dùng.
- **7 lỗ đang có ngay hôm nay** (vượt toà, sẽ thành vượt tổ chức). Ví dụ:
  - `suachua/QuanLyBaoGiaController.java:33-35`: ai đã đăng nhập cũng đọc được báo giá sửa chữa của mọi yêu cầu (H1).
  - `nguoithue/NguoiThueRepository.java:137,190`: hồ sơ người thuê chưa có hợp đồng hiện ra và sửa được bởi mọi chủ/quản lý (H4).
  - `toanha/BangGiaDichVuService.java:446`: xoá được đơn giá phòng của toà khác (H7).
- 11 điểm nữa sẽ thành lỗ khi có nhiều tổ chức: danh sách thợ toàn hệ thống, QTHT đọc dữ liệu nghiệp vụ, mã hoá đơn trùng giữa tổ chức, tài khoản mẫu trong prod…
- Bốn chỗ ngữ cảnh nghi ngờ (Tài sản, PCCC, Chi phí bảo trì, Dashboard chủ) đã đọc lại: **không phải lỗ**.

## Cách làm (em đề xuất, chi tiết ở spec)
- Gắn `to_chuc_id` vào toà, người dùng, hồ sơ người thuê; DB tự cấm phân quyền chéo tổ chức. Một hàm kiểm toà chặn tiếp ở tầng code.
- Một bộ test tự quét **mọi** endpoint: tài khoản tổ chức B gọi vào dữ liệu A phải bị từ chối. Ai thêm endpoint mới mà quên khai báo thì test đỏ.
- Dữ liệu cũ thành tổ chức "Demo". Prod khởi tạo trống với 1 QTHT.

## Lô thi công
S1 nền + chặn + vá lỗ + test chéo → (S2 tài khoản/email ‖ S5 cổng công khai ‖ S6 tên Ardo) → (S3 Nhân sự/QTHT/gói ‖ S4 UI đăng ký) → (S8 UI Nhân sự ‖ S9 chỗ cắm landing) → S7 deploy. Tối đa 3 Sonnet cùng lúc.

## Cần Chủ tịch quyết (3 câu)
1. **Một người làm cho 2 tổ chức** (thợ, người thuê ở 2 nơi): em đề xuất mỗi tổ chức một tài khoản riêng, được dùng chung email/SĐT. Mật khẩu khớp cả hai thì màn đăng nhập hỏi chọn tổ chức. Làm "một tài khoản nhiều tổ chức" để giai đoạn sau.
2. **Gói Dùng thử**: em đề xuất 2 toà, 30 phòng, 3 nhân sự, 30 ngày. QTHT đổi số được, không cần deploy. Hết hạn chỉ chặn tạo toà/phòng/nhân sự mới; hoá đơn, thu tiền, sự cố vẫn chạy để không làm hỏng việc với người thuê.
3. **Máy chủ**: prod và demo cùng chạy trên e2-small (2 GB RAM) là 2 backend Java + 2 Postgres, có thể thiếu RAM. Em đề xuất nâng lên e2-medium (4 GB) trước khi mở cho khách thật. Em chưa tra giá; S7 sẽ đo `docker stats` để chốt.

Em đã tự đặt: nhà cung cấp email Brevo (300 thư/ngày miễn phí), Resend làm phương án thay. Hạn link: xác thực email 24 giờ, mời 72 giờ, đặt lại mật khẩu 30 phút. Truy cập chéo tổ chức trả 404. Chủ tịch bác điểm nào thì em sửa spec trước khi giao S1.
