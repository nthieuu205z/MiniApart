# Lumor · Logo (vòng duyệt 1)

Trạng thái: **chờ Chủ tịch duyệt**. Chưa commit, chưa đụng code app.
Xem nhanh: mở [board.html](board.html) bằng trình duyệt (chạy offline), hoặc xem ảnh trong [screens/](screens/).

## Hướng đề xuất: Góc sáng

![Logo Lumor](svg/lumor-logo-ngang.svg)

Chữ L vẽ thành góc một căn phòng: nét đứng là tường, nét ngang là sàn. Trong góc có một ô vuông màu đồng, tách khỏi tường và sàn một khe nhỏ: ánh đèn trong phòng. Chữ L đó đứng luôn làm chữ cái đầu của tên: **L + UMOR**.

Vì sao chọn:

- Lumor gợi lumen (ánh sáng). Phòng sáng đèn là phòng có người ở, đúng điều chủ nhà mong; ý đó nằm ngay trong chữ cái đầu, không phải vẽ ngôi nhà hay chìa khoá.
- Một hình đọc được ba cách: chữ L, góc phòng, ánh đèn.
- Ô sáng lấp đúng khoảng trống mà chữ L hoa luôn để lại trước chữ kế tiếp, nên cả chữ đều nhịp hơn bản L trơn (xem `svg/kham-pha/so-sanh-l-tron.svg`).
- Chữ hoa giãn rộng, nét mảnh 11% chiều cao chữ: điềm tĩnh, sang, không chân, không nghiêng.
- Rút gọn tốt: favicon 16px vẫn ra chữ L có ô sáng, mọi cạnh rơi đúng điểm ảnh.
- Hợp họ với app và trang công khai: giữ đúng màu Mực và Đồng đang dùng.

Cả bộ chữ dựng bằng hình học (hình chữ nhật, cung tròn, nét xiên tính độ dày bù góc; xem [build.py](build.py)), **không dựa trên font nào** nên không vướng giấy phép. Mọi file logo đều là path, không có `<text>`, không nhúng ảnh; `build.py` tự kiểm điều này mỗi lần chạy.

## Sáu hướng đã khám phá

| # | Hướng | Ý tưởng | Rủi ro chính |
|---|---|---|---|
| 1 | **Góc sáng** (đề xuất) | Chữ L là góc phòng, ô sáng màu đồng nằm trong góc | Chữ L kèm ô vuông là hình đơn giản, cần tra nhãn hiệu |
| 2 | Đèn treo | Chỉ có chữ; chữ O là căn phòng, giữa treo ngọn đèn | Dây đèn mất ở cỡ nhỏ; dễ thương hơn là sang |
| 3 | Mặt tiền đêm | Chín ô cửa của một toà, phần lớn sáng đèn | Ở 16px chỉ còn ô lưới; hình toà nhà rất phổ biến |
| 4 | Khe cửa | Ô tối, một vạch sáng hắt qua khe cửa | Quá trừu tượng, không gợi tên; dễ đọc thành thanh tải |
| 5 | Bảng phòng | Lưới phòng, phòng có người sáng màu đồng | Trông như biểu đồ/lịch, gần logo Microsoft |
| 6 | Ô cửa | Chữ O thành khung cửa sổ, ô kính sáng | Phá nhịp bộ chữ tròn; gần logo Ardo cũ |

Bản vẽ từng hướng: [svg/kham-pha/](svg/kham-pha/).

## Màu

Đề xuất **giữ nguyên** bảng màu app đang dùng. Không có lý do đổi: Đồng giờ còn đọc ra ánh đèn, khớp nghĩa của tên.

| Tên | HEX | Dùng cho | Tương phản |
|---|---|---|---|
| Mực | `#14181D` | Chữ, nút chính, nền biểu tượng (trùng `--muc` của app) | 17,82:1 trên trắng · 16,80:1 trên giấy |
| Đồng | `#B98D4F` | Ô sáng của logo, chi tiết nhỏ, chữ trên nền Mực | 5,93:1 trên Mực · 3,01:1 trên trắng |
| Giấy | `#FAF8F4` | Nền trang công khai, nét sáng trong biểu tượng | có sẵn |
| Trắng | `#FFFFFF` | Nền app, thư | có sẵn |

Đồng trên trắng đạt 3:1, đủ cho hình đồ hoạ như ô sáng, nhưng **không dùng cho chữ hay nút trên nền sáng**. Chữ và nút trên nền sáng luôn là Mực. Các tỉ lệ trên do `build.py` tính và tự kiểm.

## Font đi kèm

Dùng lại hai font dự án đang có, không thêm font mới. Cả hai có subset tiếng Việt, giấy phép **SIL OFL 1.1** (dùng thương mại và nhúng web được); file giấy phép nằm trong [fonts/](fonts/).

- **Be Vietnam Pro** 400/500: tiêu đề, trang công khai, tài liệu.
- **IBM Plex Sans** 400/500: giao diện app, bảng số liệu.

Không viết lại chữ “LUMOR” bằng hai font này; tên thương hiệu luôn dùng file logo. Trong câu văn viết “Lumor”.

## Quy tắc dùng

- **Vùng an toàn:** mỗi phía để trống ít nhất bằng một cạnh ô sáng (khoảng 0,4 chiều cao chữ).
- **Logo ngang:** màn hình cao từ 24px (rộng khoảng 114px; dưới 24px khe quanh ô sáng bị nhoè); in cao từ 5 mm.
- **Biểu tượng:** từ 48px dùng `lumor-bieu-tuong.svg`; dưới 48px dùng `favicon.svg` (bám lưới 16px). Nhỏ nhất 16px.
- **Chọn bản:** nền sáng dùng `lumor-logo-ngang.svg`; nền tối dùng `lumor-trang.svg`; in một màu dùng `lumor-mono-den.svg` hoặc `lumor-mono-trang.svg` (ô sáng cùng màu chữ, giữ khe).
- **Không:** kéo giãn, nghiêng, đổi chỗ hay đổi màu ô sáng, thêm bóng đổ hay gradient, đặt bản màu lên ảnh rối.

## File

| Thư mục | Nội dung |
|---|---|
| [svg/](svg/) | `lumor-logo-ngang.svg`, `lumor-bieu-tuong.svg`, `lumor-mono-den.svg`, `lumor-trang.svg`, `favicon.svg`; thêm `lumor-mono-trang.svg`, `lumor-bieu-tuong-vuong.svg` (nền kín góc cho iOS) |
| [svg/kham-pha/](svg/kham-pha/) | `huong-1.svg` … `huong-6.svg`, `so-sanh-l-tron.svg` |
| [png/](png/) | `lumor-icon-512.png`, `lumor-icon-192.png`, `apple-touch-icon-180.png`, `favicon-48.png`, `favicon-32.png`, `favicon-16.png`, `favicon.ico` (16+32+48) |
| [screens/](screens/) | Ảnh chụp board ở 1440, chia 6 đoạn |
| [board.html](board.html) | Bảng trình bày: 6 hướng, hướng chọn, biến thể, cỡ nhỏ, vùng an toàn, màu, chữ, 5 mockup, câu hỏi |
| [build.py](build.py) | Sinh lại toàn bộ: `python3 build.py shots` (cần Chrome và ImageMagick, chạy khoảng 20 giây) |
| [fonts/](fonts/) | Be Vietnam Pro, IBM Plex Sans (woff2 + giấy phép OFL), chép từ bộ Ardo |

## Ba câu cần Chủ tịch chốt

Trả lời “duyệt” là lấy cả ba đề xuất.

1. **Giữ bảng màu Mực / Đồng / Giấy, hay đổi màu cho tên mới?** Đề xuất: giữ. Đồng đọc ra ánh đèn, khớp nghĩa Lumor; app và trang công khai không phải sửa token màu nào.
2. **Tên viết chữ hoa giãn (LUMOR) hay chữ thường (lumor)?** Đề xuất: chữ hoa. Chữ hoa giãn cho vẻ sang và điềm tĩnh; chữ l thường không có góc để đặt ô sáng, mất luôn ý chính.
3. **Tra nhãn hiệu LUMOR trước khi đổi tên trong app?** Đề xuất: có. Em tra sơ bộ trên WIPO (có dữ liệu Việt Nam) ở nhóm 9, 35, 42 ngay sau khi anh chốt hướng, trước khi đụng tới app.

## Chưa làm, cần biết

- **Chưa tra nhãn hiệu**, cả tên LUMOR lẫn hình. Chữ L kèm ô vuông là hình đơn giản; em mới so theo trí nhớ (chưa đặt cạnh logo thật), chưa thấy logo nổi tiếng nào trùng.
- Chưa có bản dọc, bộ ảnh mạng xã hội. Làm sau khi chốt hướng.
- Favicon 16px mới xem trên ảnh chụp Chrome ở tỉ lệ 1x, chưa xem trên tab thật của Safari và Firefox.
- Tên người, số liệu trong mockup chỉ để minh hoạ.
