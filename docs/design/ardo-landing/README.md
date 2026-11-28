# Ardo — landing công khai và màn tài khoản

Trạng thái: **chờ Chủ tịch duyệt** (28/11/2026). Vòng này chỉ có tài liệu và bản xem trước HTML tĩnh, chưa đụng code app.

Mở xem: [prototype/index.html](prototype/index.html) (landing) · [dang-ky.html](prototype/dang-ky.html) · [dang-nhap.html](prototype/dang-nhap.html) · [bat-dau.html](prototype/bat-dau.html). Chạy thẳng từ `file://`, không cần server. Ảnh chụp ở [screens/](screens/), số đo ở [QA.md](QA.md).

## Ai đọc trang này

- **Chính:** chủ nhà và đơn vị vận hành nhỏ (một đến vài toà nhà trọ, chung cư mini). Họ đang ghi số điện nước bằng sổ hoặc Excel, tính tiền tay và nhắn Zalo từng phòng.
- **Phụ:** người thuê, thợ, quản lý tự tạo tài khoản rồi nhập mã tham gia. Người chỉ tìm phòng được dẫn sang `/tim-phong`, không cần tài khoản.

## Thông điệp chính

**"Nhà cho thuê, hoá đơn tự tính."** Ghi chỉ số điện nước mỗi tháng, hoá đơn tính sẵn theo bậc thang, người thuê quét mã QR để trả, chủ nhà biết ngay ai đang nợ. Trang chỉ nói về tính năng đã có trong app; không có số liệu khách hàng, lời khen hay logo đối tác vì chưa có thật.

## Cấu trúc trang `/`

| # | Khối | Việc của nó |
|---|---|---|
| 1 | Màn đầu | H1, một đoạn mô tả, nút "Dùng miễn phí", link "Đang tìm phòng?". Ngay dưới là ảnh app thật: màn Hôm nay của chủ nhà và màn Tiền nhà của người thuê |
| 2 | Mỗi tháng, bốn bước | Ghi số → khoá chỉ số → gửi hoá đơn → thu tiền. Bước 1 và 3 bấm thử được: đổi chỉ số điện, hoá đơn tính lại theo bậc thang |
| 3 | Mỗi người một màn hình riêng | Chọn Chủ nhà / Quản lý / Thợ / Người thuê, mỗi vai 3–4 ý và ảnh màn hình của vai đó |
| 4 | Phòng trống tự lên trang tìm phòng | Công tắc bật/tắt đăng phòng theo từng tổ chức, kèm ảnh trang tìm phòng |
| 5 | Dữ liệu của ai, người đó thấy | Nền Mực. Tách theo tổ chức, phân quyền theo vai, nhật ký không sửa được, tiền không đi qua Ardo |
| 6 | Câu hỏi thường gặp | 6 câu: phí, nhà trọ nhỏ, mã tham gia, cài app, bậc thang, tìm phòng |
| 7 | Lời mời cuối | Ô "Tên tổ chức của bạn" và nút "Dùng miễn phí"; tên được mang sang màn Bắt đầu |
| 8 | Chân trang | Sản phẩm · Tài khoản · Người tìm phòng |

**Menu trên:** logo Ardo · Tính năng · Cách hoạt động · Tìm phòng · (mép phải) Đăng nhập dạng chữ và nút "Dùng miễn phí". Ở 390 gom vào nút "Menu", mở thành bảng toàn màn hình.

## Luồng tài khoản

Theo [spec Bản 2](../../saas/02-spec.md) (C2, §3, §4.1, E8).

1. **Tạo tài khoản** `/dang-ky`: họ tên và email. Không hỏi mật khẩu ở đây.
2. **Kiểm tra email**: link dùng 24 giờ. Bấm link → **Đặt mật khẩu** (8–128 ký tự).
3. **Bắt đầu** `/bat-dau` khi tài khoản chưa thuộc tổ chức nào:
   - "Lời mời đang chờ" (Nhận / Từ chối) nằm trên cùng nếu có.
   - **Tạo tổ chức của tôi**: nhập tên, thành chủ.
   - **Nhập mã tham gia** dạng `XXXXX-XXXXX`: xem trước tên tổ chức, vai, phòng rồi mới Xác nhận. Mã sai, hết hạn hay đã dùng đều báo cùng một câu.
4. **Đăng nhập** `/dang-nhap`: đã có tổ chức thì vào nơi dùng gần nhất, chưa có thì về màn Bắt đầu.

**Đường vào `/tim-phong`:** menu, link cạnh nút ở màn đầu, khối 4, câu hỏi cuối, chân trang, và dòng "Chỉ đang tìm phòng?" trên cả ba màn tài khoản. Trong bản xem trước, các link này mở prototype tìm phòng của vòng trước.

## Hệ thị giác

Theo [docs/brand/ardo](../../brand/ardo/README.md): nền Giấy, chữ và nút Mực, Đồng chỉ làm điểm sáng trên nền Mực. Một họ chữ Be Vietnam Pro 400/500; mảnh giao diện app dùng IBM Plex Sans như app thật. Không serif nghiêng, không gradient, không bóng đổ, không icon trang trí. Các khối phân biệt bằng nền (Giấy, Giấy đậm, Mực) thay cho đường kẻ. Ảnh sản phẩm cắt từ ảnh app V3 với dữ liệu mẫu.

## Cần Chủ tịch chốt

1. **Chữ trên nút chính.** Spec C3 ghi "Dùng thử miễn phí", bản này dùng "Dùng miễn phí". Đề xuất: giữ **"Dùng miễn phí"**, vì C4 đã bỏ gói và giới hạn, chữ "thử" làm người đọc nghĩ có hạn dùng. Duyệt thì sửa một chữ ở spec §11.
2. **Trang đón người thuê cũ (`TrangChu.tsx`).** Spec §14 để phần này cho vòng thiết kế landing. Đề xuất: **bỏ**, người tìm phòng vào thẳng `/tim-phong`; landing đã có 5 lối sang đó.
3. **Trang tìm phòng và chi tiết phòng còn mang hệ MiniApart** (màu Rừng, chữ nghiêng nhấn, tên cũ). Đề xuất: làm một đợt nhỏ đổi sang màu, chữ và logo Ardo, giữ nguyên bố cục đã duyệt, trước khi nối với landing.

## Em tự đặt, Chủ tịch bác nếu sai

- Form đăng ký không hỏi số điện thoại (spec cho phép bỏ trống); hỏi sau trong hồ sơ.
- Ô đăng nhập ghi "Email", kèm một dòng nhắc tài khoản cũ nhập số điện thoại.
- Câu trả lời về phí: "Hiện chưa thu tiền. Nếu sau này có gói trả phí, bạn sẽ được báo trước."

## Chưa làm

Màn quên mật khẩu, thư xác nhận, bộ chuyển tổ chức trong app, onboarding sau khi tạo tổ chức. Form trong bản xem trước không gửi dữ liệu đi đâu.

## Quyết định của Chủ tịch (28/11/2026)
1. Nút chính giữ chữ **"Dùng thử miễn phí"** (không đổi thành "Dùng miễn phí") — sửa prototype khi code (lô S5/S6).
2. Bỏ trang đón người thuê cũ (`TrangChu.tsx`); người tìm phòng vào thẳng `/tim-phong`.
3. Trang tìm phòng + chi tiết phòng đổi sang hệ Ardo (tên, màu, chữ; bỏ chữ nghiêng), giữ bố cục.
