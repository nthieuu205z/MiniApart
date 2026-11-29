# Lumor · Logo (vòng duyệt 2)

Trạng thái: **chờ Chủ tịch duyệt**. Chưa commit, chưa đụng code app. Bản vòng 1 (đã bị loại) giữ nguyên ở [../lumor/](../lumor/).
Xem nhanh: mở [board.html](board.html) bằng trình duyệt (chạy offline), hoặc xem [screens/hero.png](screens/hero.png) và các ảnh `board-00` … `board-06` trong [screens/](screens/).

## Hướng đề xuất: Liền nét

![Logo Lumor](svg/lumor-logo-ngang.svg)

Logo chỉ là năm chữ cái, không có hình ghép thêm. Chữ hoa tương phản không chân: nét đứng dày, nét ngang mảnh, đầu nét loe nhẹ như chữ đục trên đá. **U và M dùng chung một nét mảnh**, đó là dấu riêng của tên.

Vì sao chọn:

- Vòng 1 là bộ chữ nét đều cộng một ô vuông ghép vào, nên trông giống nhiều logo phần mềm khác. Vòng này cái đáng nhớ nằm trong chính nét chữ.
- Dày và mảnh chính là tối và sáng. Lumor gợi lumen (ánh sáng), và logo nói điều đó mà không phải vẽ ngọn đèn, ngôi nhà hay chìa khoá.
- Giọng chữ này thuộc về nhà mốt và khách sạn, không thuộc về phần mềm quản lý. Đó là khoảng cách với các sản phẩm cùng ngành.
- Chỗ nối U–M có lý do hình học: nét phải của U và nét trái của M đều là nét mảnh nên nhập làm một. Logo ngắn đi 7%, gọn hơn trên thanh menu.
- Một màu duy nhất, không chi tiết màu, không gradient. Màu Đồng lùi ra làm màu nhấn của hệ thống.

Chi tiết tay nghề (toạ độ trong [build.py](build.py)):

| Chi tiết | Giá trị |
|---|---|
| Tương phản | Nét dày 12,6 · nét mảnh 4,2 trên chiều cao chữ 100 (3:1) |
| Đầu nét | Thân chữ thắt ở giữa, loe 0,9 mỗi bên ở hai đầu |
| Vượt tuyến | Chữ O và đáy chữ U vượt 1,6 mỗi phía; mũi chữ M vượt 1,0 |
| Bù quang học | Nét tròn của O dày hơn nét đứng 0,9; nét xiên của M dày hơn 0,4 |
| Khoảng chữ | Chỉnh từng cặp bằng mắt: L–U 13 · M–O 13,5 · O–R 16,5 |
| Chữ L | Nét ngang mảnh dần rồi hất lên thành mỏ nhọn, khép khoảng trống trước chữ U |

Cả bộ chữ dựng bằng hình học, **không dựa trên font nào** nên không vướng giấy phép. Mọi file logo đều là path, không có `<text>`, không nhúng ảnh; `build.py` tự kiểm điều này và kiểm nét chung U–M trùng khít mỗi lần chạy.

## Sáu hướng đã khám phá

| # | Hướng | Ý tưởng | Rủi ro chính |
|---|---|---|---|
| 1 | **Liền nét** (đề xuất) | Chữ hoa tương phản không chân; U và M chung một nét mảnh | Nét mảnh yếu ở cỡ nhỏ (đã có bản cắt riêng); có người thấy U–M “dính nhau” |
| 2 | Vành sáng | Năm chữ tách rời; lòng chữ O lệch tâm như vành nhật thực | Chữ O lệch trục so với bốn chữ kia, dễ bị coi là lỗi nét |
| 3 | Khe sáng | Chữ khuôn thủng, hở khe ở chỗ nét dày gặp nét mảnh | Khe bít dưới 40px; dễ đọc thành chữ vỡ |
| 4 | Nét khắc | Một đường sáng mảnh chạy giữa mỗi nét dày, kiểu biển đồng | Nhoè ở cỡ menu; trông cổ, gần nhãn rượu và ngân hàng |
| 5 | Có chân | Cùng bộ xương, thêm chân mảnh phẳng lối Didot, chữ đứng | Giống rất nhiều thương hiệu thời trang, spa; chân mất ở cỡ nhỏ |
| 6 | Chấm sáng | Chữ thường nét đều; chữ o là chấm tròn màu đồng | Kém sang nhất; gần lối của vòng 1 |

Bản vẽ từng hướng: [svg/kham-pha/](svg/kham-pha/). Bản tách chữ để so với hướng 1: `svg/kham-pha/so-sanh-khong-noi.svg`.

## Màu

Đề xuất **giữ nguyên** bảng màu app đang dùng; không có lý do đủ mạnh để đổi. Khác vòng 1: logo chỉ dùng Mực (hoặc Giấy trên nền tối), Đồng không nằm trong logo.

| Tên | HEX | Dùng cho | Tương phản |
|---|---|---|---|
| Mực | `#14181D` | Logo, chữ, nút chính, nền biểu tượng (trùng `--muc` của app) | 17,82:1 trên trắng · 16,80:1 trên giấy |
| Đồng | `#B98D4F` | Màu nhấn: đường kẻ, nhãn nhỏ, chữ trên nền Mực | 5,93:1 trên Mực · 3,01:1 trên trắng |
| Giấy | `#FAF8F4` | Nền trang công khai; màu logo trên nền Mực | có sẵn |
| Trắng | `#FFFFFF` | Nền app, thư | có sẵn |

Đồng trên trắng chỉ đạt 3:1: dùng cho hình đồ hoạ, **không dùng cho chữ hay nút trên nền sáng**. Các tỉ lệ do `build.py` tính và tự kiểm.

## Font đi kèm

Dùng lại hai font dự án đang có, không thêm font mới. Cả hai có subset tiếng Việt, giấy phép **SIL OFL 1.1**; file giấy phép nằm trong [fonts/](fonts/).

- **Be Vietnam Pro** 400/500: tiêu đề, trang công khai, tài liệu.
- **IBM Plex Sans** 400/500: giao diện app, bảng số liệu.

Logo đã nhiều tính cách nên chữ đi kèm giữ trung tính; không thêm font có chân. Không gõ lại “LUMOR” bằng font; tên thương hiệu luôn dùng file logo. Trong câu văn viết “Lumor”.

## Quy tắc dùng

- **Vùng an toàn:** mỗi phía để trống ít nhất bằng bề rộng chữ L (khoảng nửa chiều cao chữ).
- **Hai bản cắt:** chữ cao từ 28px dùng `lumor-logo-ngang.svg`; từ 14 đến 28px dùng `lumor-logo-nho.svg` (nét mảnh dày hơn gấp rưỡi để không vỡ); dưới 14px dùng biểu tượng. In: bản lớn cao từ 6 mm.
- **Biểu tượng:** từ 48px dùng `lumor-bieu-tuong.svg`; dưới 48px dùng `favicon.svg` (bám lưới 16px). Nhỏ nhất 16px.
- **Chọn bản:** nền sáng dùng bản Mực; nền Mực dùng `lumor-trang.svg` (màu Giấy); in một màu dùng `lumor-mono-den.svg` hoặc `lumor-mono-trang.svg`.
- **Không:** kéo giãn, nghiêng, tô hai màu, tách U khỏi M, thêm bóng đổ hay gradient, đặt lên ảnh rối.

## File

| Thư mục | Nội dung |
|---|---|
| [svg/](svg/) | `lumor-logo-ngang.svg`, `lumor-trang.svg`, `lumor-mono-den.svg`, `lumor-mono-trang.svg`, `lumor-logo-nho.svg`, `lumor-logo-nho-trang.svg`, `lumor-bieu-tuong.svg`, `lumor-bieu-tuong-vuong.svg` (nền kín góc cho iOS), `lumor-bieu-tuong-dong.svg` (phương án câu 2), `lumor-bieu-tuong-vien.svg`, `favicon.svg` |
| [svg/kham-pha/](svg/kham-pha/) | `huong-1.svg` … `huong-6.svg`, `so-sanh-khong-noi.svg` |
| [png/](png/) | `lumor-icon-512.png`, `lumor-icon-192.png`, `apple-touch-icon-180.png`, `favicon-48.png`, `favicon-32.png`, `favicon-16.png`, `favicon.ico` (16+32+48) |
| [screens/](screens/) | `hero.png` (3200×1800) và ảnh chụp board ở 1440, chia 7 đoạn |
| [board.html](board.html) | Bảng trình bày: 6 hướng, hướng chọn, biến thể, cỡ nhỏ, vùng an toàn, màu, chữ, 5 mockup, câu hỏi |
| [hero.html](hero.html) | Nguồn của ảnh hero |
| [build.py](build.py) | Sinh lại toàn bộ: `python3 build.py shots` (cần Chrome và ImageMagick, khoảng 45 giây); `python3 build.py svg` chỉ sinh SVG |
| [fonts/](fonts/) | Be Vietnam Pro, IBM Plex Sans (woff2 + giấy phép OFL), chép từ bộ vòng 1 |

## Ba câu cần Chủ tịch chốt

Trả lời “duyệt” là lấy cả ba đề xuất.

1. **U và M chung nét, hay năm chữ tách rời?** Đề xuất: chung nét. Đó là dấu riêng duy nhất của logo. Bản tách đã vẽ sẵn (`so-sanh-khong-noi.svg`), đổi mất một phút.
2. **Chữ L trên icon app: màu Giấy hay màu Đồng?** Đề xuất: Giấy. Rõ nhất ở 16px và giữ logo một màu; Đồng trên Mực nổi hơn nhưng dễ ngả sang lối “vàng trên đen”.
3. **Tra nhãn hiệu LUMOR trước khi đưa vào app?** Đề xuất: có. Em tra sơ bộ trên WIPO (có dữ liệu Việt Nam) ở nhóm 9, 35, 42 ngay sau khi anh chốt hướng.

## Chưa làm, cần biết

- **Chưa tra nhãn hiệu**, cả tên LUMOR lẫn dáng chữ. Chữ hoa tương phản là lối chữ nhiều nhà mốt dùng; em chưa đặt cạnh logo thật nào để so.
- Chưa thử logo với người ngoài: chưa biết người lần đầu thấy có đọc ngay ra “LUMOR” ở chỗ nối U–M không.
- Favicon và bản nhỏ mới xem trên ảnh chụp Chrome ở tỉ lệ 1x, chưa xem trên tab thật của Safari, Firefox hay màn hình điện thoại.
- Chưa có bản dọc, bộ ảnh mạng xã hội, bản in thử. Làm sau khi chốt hướng.
- Tên người, số liệu trong mockup chỉ để minh hoạ.
