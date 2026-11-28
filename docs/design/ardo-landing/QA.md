# QA — Ardo landing và màn tài khoản

Đo ngày 28/11/2026 bằng Chrome headless qua [tools/shoot.mjs](tools/shoot.mjs). Chạy lại: `node tools/shoot.mjs` từ thư mục này. Kết quả thô ở [screens/qa.json](screens/qa.json).

Phạm vi: 30 ảnh, trong đó 25 lượt có đo, trên 12 màn và trạng thái, ở 1440 / 1024 / 390.

## Tiêu chí

| Tiêu chí | Cách đo | Kết quả |
|---|---|---|
| Không cuộn ngang ở 390 | `scrollWidth − clientWidth`, và phần tử nào tràn mép phải | **0 px** ở cả 25 lượt, không phần tử nào tràn |
| Chữ thân ≥ 16px ở 390 | cỡ chữ tính được của mọi đoạn chữ đang hiện | **Đạt**, không đoạn nào dưới 16px |
| Tương phản ≥ 4,5 | chữ so với nền thật phía sau, 1.038 đoạn chữ | **Thấp nhất 5,09** (tên vai chưa chọn, trên nền Giấy) |
| Vùng chạm ≥ 44px | khung của mọi link, nút, ô nhập | **Đạt**, 0 vùng nhỏ hơn |
| Một h1 mỗi trang | đếm `h1` trong DOM | **1** ở cả 25 lượt, kể cả ba trạng thái của màn đăng ký |
| Tiếng Việt không chồng dấu | giãn dòng nhỏ nhất của tiêu đề, và xem ảnh | **1,06**; xem ảnh không thấy dấu chạm dòng trên |
| Tiêu đề không quá 2 dòng | đếm dòng của h1, h2 | **Đạt** ở cả ba bề ngang |
| `prefers-reduced-motion` | chụp và đo ở chế độ giảm chuyển động | **Đạt**, 0 phần tử bị ẩn; trang hiện đủ không cần hiệu ứng |
| Lỗi console, ảnh hỏng, ảnh thiếu `alt` | đọc từ trang | **0 / 0 / 0** |

Tương phản các cặp màu của hệ: Mực trên Giấy 16,8 · chữ phụ trên Giấy 7,72 · chữ phụ trên Giấy đậm 7,02 · chữ sáng phụ trên Mực 10,3 · chữ báo lỗi trên Giấy đậm 5,6 · chữ gợi ý trong ô nhập 4,81. Đồng không dùng làm chữ.

## Kiểm thêm

- **Có chuyển động:** cuộn hết trang ở 1440 và 390, cả 16 khối hiện dần đều hiện đủ, không khối nào kẹt ở trạng thái ẩn.
- **Tính thử hoá đơn:** số điện 420 → dùng 132, tiền điện 453.000 ₫, tổng 3.878.000 ₫; 384 → dùng 96, 311.000 ₫. Nhập số nhỏ hơn tháng trước hoặc để trống → hiện lỗi, hoá đơn giữ lần tính hợp lệ gần nhất.
- **Chọn vai:** bấm tab Thợ → chỉ bảng Thợ hiện. Đổi tab bằng phím mũi tên.
- **Menu điện thoại:** mở bằng nút, đóng bằng nút Đóng hoặc Esc (dùng `<dialog>` của trình duyệt).
- **Mã tham gia:** `7K2MQ-9XA4T` và `7k2mq9xa4t` → hiện xem trước; `ABC`, mã có ký tự I L O U → báo lỗi.
- **Nội dung:** các câu về nhật ký không sửa được, đặt lịch xem phòng không cần tài khoản và tính bậc thang đã đối chiếu với code backend. Câu về tách dữ liệu theo tổ chức theo spec Bản 2, chưa có trong code.

## Đã sửa sau khi tự xem ảnh

- Landing 390 cuộn ngang 410px do khối ảnh sản phẩm không co theo màn hình → sửa bố cục khối đó.
- Trạng thái "Kiểm tra email" có 2 h1 → gỡ hẳn trạng thái không dùng khỏi DOM.
- Chữ câu trả lời trong ô câu hỏi đang đóng tương phản 1,48 (chữ sáng trên nền sáng) → đổi màu theo trạng thái đóng/mở.
- Tiêu đề "Phòng trống tự lên trang tìm phòng" rớt 3 dòng → cho tiêu đề chiếm cả bề ngang.
- Nút trên menu 15px ở 390 → 16px.
- Ảnh bước "Khoá chỉ số" bị thu nhỏ khó đọc ở 390 → giữ cỡ chữ, cắt mép phải.
- Ảnh công nợ bị cắt ngang một dòng → cắt lại ảnh nguồn.
- Màn đăng ký hỏi mật khẩu, mã tham gia sai định dạng → sửa theo spec Bản 2.

## Chưa kiểm

- Safari, Firefox và điện thoại thật; mới đo trên Chrome headless.
- Trình đọc màn hình. Bàn phím mới thử ở tab chọn vai và menu.
- Các trạng thái phụ (vai, mã, lời mời) chỉ chụp ở 1440 và 390, không chụp ở 1024.
- Ở 1024 và 1440 có chữ 15px trong các mảnh giao diện app và ghi chú nhỏ. Tiêu chí 16px chỉ đặt cho 390 nên để nguyên.
- Trang tìm phòng mà các link trỏ tới là prototype vòng trước, không đo lại ở đây.

## Dung lượng

`screens/` 3,6 MB (giới hạn 8 MB). `prototype/` 816 KB gồm font và 12 ảnh sản phẩm.
