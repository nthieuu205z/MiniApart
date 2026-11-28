# Ardo — hồ sơ duyệt (1 trang)

Bản 2 (28/11/2026). Chủ tịch đã duyệt bản 1 kèm 3 thay đổi; bộ hồ sơ đã sửa theo.

## Đổi so với bản trước

| Khâu | Bản 1 | Bản 2 |
|---|---|---|
| Danh tính | Mỗi tổ chức một tài khoản; trùng email/SĐT thì hỏi chọn tổ chức lúc đăng nhập | **Một tài khoản dùng cho nhiều tổ chức.** Bảng mới `TAI_KHOAN` giữ email + mật khẩu; `NGUOI_DUNG` thành "thành viên" (một người trong một tổ chức, mang vai). Ai cũng tự đăng ký bằng email; SĐT chỉ là liên hệ |
| Ai tạo ai | CHU mời QL/THO bằng link; CHU/QL tạo tài khoản người thuê | Người dùng tự có tài khoản, rồi vào tổ chức bằng **mã tham gia** (theo vai/toà/hồ sơ, có hạn, số lần, thu hồi; QUAN_LY cần Chủ duyệt) hoặc được Chủ/Quản lý **thêm bằng email** (bấm Nhận để vào) |
| Chuyển nơi làm | Đăng xuất, đăng nhập tài khoản khác | **Bộ chuyển tổ chức** ở khung app; người chưa thuộc tổ chức nào vào màn **Bắt đầu**: Tạo tổ chức của tôi / Nhập mã tham gia |
| Gói | Dùng thử 2 toà / 30 phòng / 3 nhân sự / 30 ngày | **Bỏ hẳn**, không giữ chỗ cắm |
| Máy chủ | Đề xuất nâng e2-medium | Chạy **e2-small**, S7 đo RAM; vượt ngưỡng thì nâng ngay, không cần duyệt chi |
| Logo | Chưa có | "Ô cửa sáng đèn", Mực `#14181D` + Đồng `#B98D4F`; S6 đưa vào app |
| Lô | 9 lô S1–S9 | **8 lô**: bỏ phần gói, S3 thành Thành viên + mã tham gia, S9 gộp vào S4 |

Giữ nguyên: S1 là nền + vá 18 lỗ + test quét mọi endpoint (thêm 4 tài khoản thuộc hai tổ chức để chứng minh không lẫn dữ liệu giữa hai nơi của cùng một người), cổng công khai, email Brevo, sao lưu, 404 cho truy cập chéo.

## Hồ sơ

| File | Nội dung |
|---|---|
| [01-ra-soat-tach-du-lieu.md](01-ra-soat-tach-du-lieu.md) | Rà soát 184 endpoint / 47 controller, lỗ hổng, bảng dữ liệu → tổ chức (bản 2 chỉ sửa các dòng bị đổi mô hình) |
| [02-spec.md](02-spec.md) | Spec: dữ liệu, đăng nhập + chuyển tổ chức, đăng ký/xác thực, mã tham gia, cơ chế chặn, giao diện, QTHT, email, cổng công khai, bảo mật, nghiệm thu |
| [03-plan-thi-cong.md](03-plan-thi-cong.md) + [briefs/](briefs/) | 8 lô, mỗi lô một brief giao thẳng cho Sonnet (worktree, file, lệnh test, nghiệm thu) |

## Ai tạo ai

| Ai | Có tài khoản bằng | Vào tổ chức bằng |
|---|---|---|
| Chủ (CHU) | tự đăng ký email | tự tạo tổ chức ở màn Bắt đầu |
| Quản lý (QL) | tự đăng ký email | mã QUAN_LY của một toà (Chủ duyệt) hoặc Chủ thêm bằng email |
| Thợ (THO) | tự đăng ký email | mã THO hoặc Chủ thêm bằng email |
| Người thuê | tự đăng ký email | mã gắn đúng hồ sơ của mình (Chủ/QL tạo từ hồ sơ hợp đồng, gửi Zalo) hoặc được thêm bằng email |
| QTHT | lệnh khởi tạo khi deploy | vai nền tảng, không thuộc tổ chức nào |

Tài khoản mẫu trong demo (chưa có email) vẫn đăng nhập bằng SĐT như cũ.

## Lô thi công
**S1** nền + tài khoản toàn cục + chặn + vá lỗ + test quét → (S2 tài khoản/email/chuyển tổ chức ‖ S5 cổng công khai ‖ S6 tên + logo Ardo) → **S3** mã tham gia/thành viên/QTHT → (S4 UI tài khoản + Bắt đầu + bộ chuyển + chỗ cắm landing ‖ S8 UI Thành viên/Nền tảng) → **S7** deploy. Tối đa 3 Sonnet cùng lúc.

## Cần Chủ tịch quyết (3 câu, trả "duyệt" là lấy hết đề xuất)
1. **Thêm bằng email có cần người kia bấm "Nhận" không?** Em đề xuất có: Chủ thấy cùng một câu "Đã gửi lời mời" dù email đó đã có tài khoản hay chưa, nên không ai dò được ai đang dùng Ardo; và không ai bị kéo vào tổ chức lạ mà không biết. Người được mời bấm Nhận một lần trong app hoặc từ thư.
2. **Một người chỉ một vai trong một tổ chức.** Em đề xuất vậy; người vừa làm quản lý vừa thuê phòng ở cùng một tổ chức để giai đoạn sau. Làm cho hai tổ chức khác nhau thì không bị giới hạn.
3. **Người thuê không có email** không có tài khoản mới; họ vẫn nhận hoá đơn qua Zalo/in như hiện nay. Em đề xuất chấp nhận vì anh đã chốt đăng ký bằng email; muốn mở cho họ thì phải quay lại đăng nhập SĐT có xác thực (cần SMS).

Em đã tự đặt (anh bác được): giữ tên bảng `NGUOI_DUNG` cho "thành viên" thay vì tạo bảng `THANH_VIEN_TO_CHUC` (so sánh ở spec §1.2, đỡ sửa 51 truy vấn phân quyền và tự tách việc của thợ theo tổ chức); mật khẩu đặt ở bước xác thực email chứ không ở form đăng ký (chặn đăng ký trước bằng email người khác); mã tham gia 10 ký tự, sai 10 lần/giờ thì khoá; mời bằng SĐT chỉ tạo mã để gửi Zalo, không tự định tuyến theo SĐT.
