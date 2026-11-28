# Ardo · Logo (vòng duyệt 1)

Trạng thái: **chờ Chủ tịch duyệt**. Chưa commit, chưa đụng code app.
Xem nhanh: mở [board.html](board.html) bằng trình duyệt (chạy offline), hoặc xem ảnh trong [screens/](screens/).

## Hướng đề xuất: Ô cửa sáng đèn

![Logo Ardo](svg/ardo-logo-ngang.svg)

Chữ A vẽ thành một ô cửa vòm có thanh ngang, ô phía trên sáng màu đồng như căn phòng đã có người ở. Chữ A đó đứng luôn làm chữ cái đầu của tên: **A + rdo**.

Vì sao chọn:

- Nói đúng điều chủ nhà cần (phòng có người thuê, đèn sáng) mà không vẽ ngôi nhà hay chìa khoá.
- Một hình đọc được ba cách: chữ A, ô cửa vòm, phòng sáng đèn.
- Biểu tượng và tên là một khối, nên logo ngắn và có nét riêng ngay trong chữ.
- Rút gọn tốt: ở 16px vẫn ra chữ A có ô sáng.
- Hợp họ với app và trang công khai: dùng lại đúng màu mực `--muc`, thêm một điểm màu ấm duy nhất.

Cả bộ chữ dựng bằng hình học từ một vòng tròn và một nét thẳng (xem [build.py](build.py)), **không dựa trên font nào** nên không vướng giấy phép. Mọi file logo đều là path, không có `<text>`, không nhúng ảnh.

## Sáu hướng đã khám phá

| # | Hướng | Ý tưởng | Rủi ro chính |
|---|---|---|---|
| 1 | **Ô cửa sáng đèn** (đề xuất) | Chữ A là ô cửa vòm, ô trên sáng màu đồng, đứng làm chữ đầu của tên | Chữ A đầu vòm không hiếm, cần tra nhãn hiệu |
| 2 | Bản lề | Chỉ có chữ; nét thẳng tách khỏi nét cong như cánh cửa trên bản vẽ | Không có biểu tượng cho icon app, khe hở mất ở cỡ nhỏ |
| 3 | Mặt bằng | Mặt bằng phòng nhìn từ trên, cung mở cửa màu đồng | Nhiều chi tiết, ở 16px chỉ còn ô vuông; thiên kỹ thuật |
| 4 | Cửa tròn | Chữ o là ô cửa tròn hé mở | Dễ đọc thành nút sáng/tối; icon không gợi tên |
| 5 | Ấn triện | Con dấu vuông màu son, chữ A nét thẳng | Màu son trùng màu báo nợ trong app; dáng công chứng |
| 6 | Tầng | Các sàn xếp chồng thành dáng chữ A | Dễ đọc thành biểu đồ hoặc wifi |

Bản vẽ từng hướng: [svg/kham-pha/](svg/kham-pha/).

## Màu

| Tên | HEX | Dùng cho | Tương phản |
|---|---|---|---|
| Mực | `#14181D` | Chữ, nút chính, nền biểu tượng (trùng `--muc` của app) | 17,82:1 trên trắng · 16,80:1 trên giấy |
| Đồng | `#B98D4F` | Ô sáng của logo, chi tiết nhỏ, chữ trên nền Mực | 5,93:1 trên Mực · 3,01:1 trên trắng |
| Giấy | `#FAF8F4` | Nền trang công khai, nét sáng trong biểu tượng | có sẵn |
| Trắng | `#FFFFFF` | Nền app, thư | có sẵn |

Đồng **không dùng cho chữ hay nút trên nền sáng** (chỉ 3,01:1). Chữ và nút trên nền sáng luôn là Mực. Các tỉ lệ trên do `build.py` tính và tự kiểm mỗi lần chạy.

## Font đi kèm

Dùng lại hai font dự án đang có, không thêm font mới. Cả hai có subset tiếng Việt, giấy phép **SIL OFL 1.1** (dùng thương mại và nhúng web được); file giấy phép nằm trong [fonts/](fonts/).

- **Be Vietnam Pro** 400/500: tiêu đề, trang công khai, tài liệu.
- **IBM Plex Sans** 400/500: giao diện app, bảng số liệu.

Không viết lại chữ "Ardo" bằng hai font này; tên thương hiệu luôn dùng file logo.

## Quy tắc dùng

- **Vùng an toàn:** mỗi phía để trống ít nhất nửa chiều cao chữ A.
- **Logo ngang:** màn hình cao từ 20px (rộng khoảng 56px); in cao từ 6 mm.
- **Biểu tượng:** từ 48px dùng `ardo-bieu-tuong.svg`; dưới 48px dùng `favicon.svg` (nét đậm gấp đôi, ô sáng liền khung, bám lưới 16px). Nhỏ nhất 16px.
- **Chọn bản:** nền sáng dùng `ardo-logo-ngang.svg`; nền tối dùng `ardo-trang.svg`; in một màu dùng `ardo-mono-den.svg` hoặc `ardo-mono-trang.svg`.
- **Không:** kéo giãn, nghiêng, đổi màu ô sáng, thêm bóng đổ hay gradient, đặt bản màu lên ảnh rối.

## File

| Thư mục | Nội dung |
|---|---|
| [svg/](svg/) | `ardo-logo-ngang.svg`, `ardo-bieu-tuong.svg`, `ardo-mono-den.svg`, `ardo-trang.svg`, `favicon.svg`; thêm `ardo-mono-trang.svg`, `ardo-bieu-tuong-vuong.svg` (nền kín góc cho iOS) |
| [png/](png/) | `ardo-icon-512.png`, `ardo-icon-192.png`, `apple-touch-icon-180.png`, `favicon-32.png`, `favicon-16.png` |
| [screens/](screens/) | Ảnh chụp board ở 1440, chia 6 đoạn |
| [board.html](board.html) | Bảng trình bày: 6 hướng, hướng chọn, biến thể, cỡ nhỏ, màu, chữ, 5 mockup |
| [build.py](build.py) | Sinh lại toàn bộ: `python3 build.py shots` (cần Chrome và ImageMagick) |

## Ba câu cần Chủ tịch chốt

Trả lời "duyệt" là lấy cả ba đề xuất.

1. **Logo ngang: chữ A đứng luôn làm chữ đầu, hay ô biểu tượng đứng riêng cạnh chữ "ardo"?** Đề xuất: chữ A làm chữ đầu. Ngắn hơn, riêng hơn, và tránh đọc thành "A ardo". Bản để so: `svg/kham-pha/ngang-phuong-an-b.svg`.
2. **Có giữ màu Đồng làm điểm sáng không, hay chỉ đen trắng?** Đề xuất: giữ. Đây là chi tiết duy nhất mang hơi ấm, và app chưa dùng tông này cho trạng thái nào.
3. **Ô sáng lùi vào khung một khe nhỏ, hay liền khung ở mọi cỡ?** Đề xuất: lùi vào ở cỡ lớn, liền khung ở favicon. Muốn một dáng duy nhất thì chọn liền khung.

## Chưa làm, cần biết

- **Chưa tra nhãn hiệu.** Chữ A đầu vòm gợi tới một số logo có sẵn (Arc của The Browser Company, các thương hiệu nội thất và bất động sản dùng hình cửa vòm). Em mới so theo trí nhớ, chưa đặt cạnh logo thật và chưa tra WIPO hay Cục SHTT.
- Chưa có bản dọc, `favicon.ico`, bộ ảnh mạng xã hội. Làm sau khi chốt hướng.
- Favicon 16px mới xem trên ảnh chụp Chrome ở tỉ lệ 1x, chưa xem trên tab thật của Safari và Firefox.
- Tên miền, tên người, số liệu trong mockup chỉ để minh hoạ.
