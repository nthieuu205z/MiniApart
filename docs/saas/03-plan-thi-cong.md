# 03 — Plan thi công Ardo

Căn cứ: [02-spec.md](02-spec.md) (gọi tắt "spec") và [01-ra-soat-tach-du-lieu.md](01-ra-soat-tach-du-lieu.md) (gọi tắt "rà soát"). Mỗi lô có một brief riêng trong [briefs/](briefs/) để giao thẳng cho một Sonnet.

## 1. Các lô

| Lô | Tên | Phần | Phụ thuộc | Song song được với | Ước lượng |
|---|---|---|---|---|---|
| [S1](briefs/s1-nen-to-chuc.md) | Nền tổ chức + migration + lớp chặn + vá lỗ + test chéo tổ chức | backend | — | không lô nào (mọi lô khác dựa trên nó) | lớn |
| [S2](briefs/s2-tai-khoan-email.md) | Luồng tài khoản + email + rate limit | backend | S1 | S5, S6 | lớn |
| [S3](briefs/s3-nhan-su-nen-tang-goi.md) | API Nhân sự, QTHT nền tảng, giới hạn gói | backend | S1, S2 | S5, S6, S4 | vừa |
| [S4](briefs/s4-ui-dang-ky-onboarding.md) | UI đăng ký, xác thực, nhận tài khoản, quên mật khẩu, chọn tổ chức, onboarding | frontend | S2 | S3, S5, S6 | vừa |
| [S5](briefs/s5-cong-cong-khai.md) | Cổng công khai: cờ đăng phòng, ảnh phòng, gom `/tim-phong` (API + UI nhập) | backend + frontend | S1 | S2, S3, S4, S6 | vừa |
| [S6](briefs/s6-thuong-hieu-ardo.md) | Đổi tên hiển thị MiniApart → Ardo, nội dung thông báo mang tên tổ chức | cả hai | S1 | S2–S5 (chỉ đụng chuỗi chữ) | nhỏ |
| [S7](briefs/s7-deploy.md) | Deploy prod trống + demo, khởi tạo QTHT, email DNS, sao lưu | deploy | S1–S6, S8, S9 | — (cuối) | vừa |
| [S8](briefs/s8-ui-nhan-su-nen-tang.md) | UI màn Nhân sự, màn Nền tảng (QTHT), nút link người thuê | frontend | S3 | S5, S6, S9 | vừa |
| [S9](briefs/s9-cho-cam-landing.md) | Chỗ cắm landing Ardo ở `/` | frontend | S4 (tuyến `/dang-ky`) | S5, S6, S8 | nhỏ |

Thứ tự đề xuất: **S1** → (S2 ‖ S5 ‖ S6) → (S3 ‖ S4) → (S8 ‖ S9) → **S7**. Tối đa 3 Sonnet chạy cùng lúc, mỗi lô một worktree riêng, nhánh `saas/sN-...` tạo từ `saas/spec` sau khi lô phụ thuộc đã được gộp.

```
S1 ──┬── S2 ──┬── S3 ── S8 ──┐
     │        └── S4 ── S9 ──┤
     ├── S5 ─────────────────┼── S7
     └── S6 ─────────────────┘
```

Hai lô song song có đụng cùng file (biết trước):
- S2 sửa danh sách miễn đăng nhập ở `auth/AuthWebConfig.java:21-25`; S5 không cần đụng (`/api/public/**` đã được miễn sẵn).
- S2 và S5 cùng thêm bộ lọc rate limit: S2 tạo filter, S5 chỉ đăng ký thêm nhóm route `dat-lich-hen` → S5 gộp sau S2.
- S6 sửa chuỗi trong `congKhai/*.tsx` mà S5 cũng sửa: S6 gộp **sau** S5.
- S4 và S9 cùng sửa `congKhai/tuyen.ts`, `App.tsx`: S9 làm sau S4.

## 2. Quy tắc chung cho mọi lô

1. Đọc brief của lô, mục spec được dẫn, và mục rà soát được dẫn trước khi sửa. Không làm ngoài danh sách "File được sửa"; cần sửa thêm thì dừng và báo.
2. Mỗi lỗ hổng/hành vi bảo mật: **viết test đỏ trước**, chạy thấy đỏ, rồi mới sửa.
3. Migration mới đánh số tiếp từ V65 theo thứ tự gộp: S1 = V65, S2 = V66, S3 = V67, S5 = V68. Không sửa file migration cũ (hỏng checksum Flyway).
4. Lệnh kiểm (chạy ở gốc worktree):
   - backend: `cd backend && ./gradlew test` (cần Docker cho Testcontainers)
   - frontend: `cd frontend && npm test && npm run build`
5. Mọi lô xong khi: test cũ + test mới xanh, không còn `TODO` mới, báo cáo theo mẫu ở cuối brief (file đã sửa, số test trước/sau, nghiệm thu từng dòng có bằng chứng lệnh + kết quả).
6. Không commit, không push: người điều phối commit sau khi duyệt.
7. Không đổi package Java, tên DB, role DB `miniapart_app`, tên volume.

## 3. Nghiệm thu tổng

Sau S7, chạy trên `demo.<domain>` và prod theo bảng "anh sẽ thấy gì" ở spec §12, cộng:
- `TachToChucIntegrationTest` xanh và phủ 100% handler (đếm handler = đếm dòng bảng mẫu + miễn, test `DanhMucEndpointTest` khẳng định).
- 7 lỗ đang có (H1, H2, H4–H8) và 11 điểm sẽ thành lỗ (H3, H9–H18) của rà soát đều có test tên chứa mã `H<n>`: `grep -rn "H[0-9]\+" backend/src/test | …` ra đủ 18 mã.
- `grep -rn "MiniApart" frontend/src frontend/index.html backend/src/main/java backend/src/main/resources/templates` chỉ còn tên kỹ thuật được liệt kê ở S6.

## 4. Rủi ro chung

| Rủi ro | Cách giữ |
|---|---|
| Migration V65 chạy trên DB demo đang có dữ liệu thật của buổi trình diễn | S1 có test chạy V1→V65 trên bản sao dữ liệu demo (seeder) và kiểm đếm hàng trước/sau; S7 sao lưu trước khi nâng |
| Test chéo tổ chức chặn nhầm luồng hợp lệ | lượt "cùng tổ chức" trong cùng bộ test (spec §4.4) |
| Đổi đăng nhập SĐT → email/SĐT làm hỏng 743 test hiện có | giữ đăng nhập SĐT y nguyên; chỉ thêm nhánh email và nhánh chọn tổ chức |
| S1 quá lớn cho một phiên | brief S1 chia 4 bước, mỗi bước test xanh mới sang bước sau; được phép báo dừng giữa bước |
