# 03 — Plan thi công Ardo

Bản 2 (28/11/2026), theo spec bản 2. Căn cứ: [02-spec.md](02-spec.md) (gọi tắt "spec") và [01-ra-soat-tach-du-lieu.md](01-ra-soat-tach-du-lieu.md) (gọi tắt "rà soát"). Mỗi lô có một brief riêng trong [briefs/](briefs/) để giao thẳng cho một Sonnet không đọc hội thoại.

## 1. Các lô (8)

| Lô | Tên | Phần | Phụ thuộc | Song song được với | Ước lượng |
|---|---|---|---|---|---|
| [S1](briefs/s1-nen-to-chuc.md) | Nền tổ chức + tài khoản toàn cục + thành viên + migration V65 + lớp chặn + vá lỗ + test quét (có tài khoản hai nơi) | backend | — | không lô nào | lớn |
| [S2](briefs/s2-tai-khoan-email.md) | Đăng ký/xác thực/quên/đặt lại qua email, đăng nhập email, token chưa chọn tổ chức, chuyển tổ chức, tạo tổ chức, rate limit; gỡ SMS (V66) | backend | S1 | S5, S6 | lớn |
| [S3](briefs/s3-thanh-vien-ma-tham-gia-nen-tang.md) | Mã tham gia, thêm bằng email, duyệt/khoá/đổi toà thành viên, QTHT nền tảng; gỡ màn QTHT cũ (V67) | backend | S1, S2 | S5, S6 | lớn |
| [S4](briefs/s4-ui-tai-khoan-chuyen-to-chuc.md) | UI tài khoản, màn Bắt đầu, nhập mã, lời mời, bộ chuyển tổ chức, onboarding, chỗ cắm landing `/` | frontend | S2, S3 | S8 | vừa |
| [S5](briefs/s5-cong-cong-khai.md) | Cổng công khai: cờ đăng phòng, ảnh phòng, gom `/tim-phong` (V68) | backend + frontend | S1 (S2 cho filter rate limit) | S2, S3, S6 | vừa |
| [S6](briefs/s6-thuong-hieu-ardo.md) | Tên Ardo + logo "Ô cửa sáng đèn" + favicon + màu Mực/Đồng | cả hai | S1 | S2, S3, S5 | nhỏ |
| [S7](briefs/s7-deploy.md) | Deploy prod trống + demo trên e2-small (thiếu thì nâng), khởi tạo QTHT, email DNS, sao lưu | deploy | S1–S6, S8 | — (cuối) | vừa |
| [S8](briefs/s8-ui-thanh-vien-nen-tang.md) | UI Thành viên + mã tham gia, màn Nền tảng (QTHT), nút "Mời vào Ardo" ở hồ sơ | frontend | S3 | S4 | vừa |

Thứ tự: **S1** → (S2 ‖ S5 ‖ S6) → **S3** → (S4 ‖ S8) → **S7**. Tối đa 3 Sonnet cùng lúc, mỗi lô một worktree + nhánh `saas/sN-…` tạo từ `saas/spec` **sau khi** điều phối đã gộp các lô phụ thuộc vào `saas/spec`.

```
S1 ──┬── S2 ── S3 ──┬── S4 ──┐
     │              └── S8 ──┤
     ├── S5 ─────────────────┼── S7
     └── S6 ─────────────────┘
```

Đổi so với bản 1: lô gói cước bỏ hẳn (C4); S3 thành Thành viên + mã tham gia + Nền tảng; S9 (chỗ cắm landing) gộp vào S4 vì cùng sửa `congKhai/tuyen.ts` và `App.tsx`; S4 chờ cả S3 vì màn Bắt đầu cần API mã tham gia; S6 thêm logo; S7 chạy e2-small, đo rồi nâng nếu thiếu.

Hai lô song song có đụng cùng file (biết trước):
- S2 tạo filter rate limit; S5 chỉ đăng ký thêm nhóm `dat-lich-hen` → S5 gộp sau S2 (S2 chưa gộp thì S5 để rate limit lại, ghi trong báo cáo).
- S6 sửa chuỗi/logo trong `congKhai/*.tsx` mà S5 cũng sửa → S6 gộp **sau** S5.
- S4 và S8 cùng sửa `App.tsx` (S4: tuyến công khai + `/bat-dau`; S8: tuyến `/thanh-vien`, `/nen-tang`) → lô gộp sau rebase lên `saas/spec`, giữ cả hai nhóm tuyến.
- S6 sửa `design/shell/TopBar.tsx` (logo), S4 sửa cùng file (bộ chuyển tổ chức) → S6 gộp trước khi S4 tách nhánh.

## 2. Quy tắc chung cho mọi lô

1. Đọc brief của lô, mục spec được dẫn, mục rà soát được dẫn trước khi sửa. Không làm ngoài danh sách "File được sửa"; cần sửa thêm thì dừng và báo.
2. Mỗi lỗ hổng/hành vi bảo mật: **viết test đỏ trước**, chạy thấy đỏ, rồi mới sửa.
3. Migration mới đánh số theo lô: S1 = V65, S2 = V66, S3 = V67, S5 = V68. Không sửa file migration cũ (hỏng checksum Flyway).
4. Worktree (chạy từ checkout spec `/Users/nthieuu/Documents/PRJ/Ardo-spec`): `git worktree add ../Ardo-sN -b saas/sN-<slug> saas/spec`; frontend lần đầu `cd frontend && npm ci`.
5. Lệnh kiểm (chạy ở gốc worktree):
   - backend (trong docker, không cần JDK trên máy):
     `docker run --rm -v "$PWD":/repo -w /repo/backend -v /var/run/docker.sock:/var/run/docker.sock -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal -v gradle-cache:/root/.gradle eclipse-temurin:24-jdk-noble sh ./gradlew test`
   - frontend: `cd frontend && npx tsc -b && npx vitest run && npm run build`
   - đếm test đầu và cuối lô: `grep -rho "@Test" backend/src/test | wc -l`; số test frontend lấy từ dòng `Tests` của vitest.
6. Chạy local để nghiệm thu: `FRONTEND_PORT=518N ARDO_EMAIL_PROVIDER=log docker compose -p ardo-sN up -d --build` → `http://127.0.0.1:518N` (N = số lô); xong thì `docker compose -p ardo-sN down` (không `-v` trên stack khác). Link trong thư đọc bằng `docker compose -p ardo-sN logs backend | grep HopThuDev`.
7. Mọi lô xong khi: test cũ + test mới xanh, không còn `TODO` mới, báo cáo theo mẫu cuối brief (file đã sửa, số test trước/sau, nghiệm thu từng dòng có lệnh + kết quả).
8. **Không commit, không push, không merge**: điều phối commit sau khi duyệt.
9. Không đổi package Java, tên DB, role DB `miniapart_app`, tên volume, tên bảng `NGUOI_DUNG`.
10. UI dùng logo và màu theo spec C8: chữ/nút chính Mực `#14181D` (`--muc`), Đồng `#B98D4F` chỉ cho điểm nhấn hoặc chữ trên nền Mực.

## 3. Nghiệm thu tổng

Sau S7, chạy trên `demo.<domain>` và prod theo bảng "anh sẽ thấy gì" ở spec §12, cộng:
- `TachToChucIntegrationTest` xanh, phủ 100% handler (đếm handler = đếm dòng bảng mẫu + miễn, `DanhMucEndpointTest` khẳng định), chạy với 8 danh tính trong đó 4 tài khoản hai nơi.
- 7 lỗ đang có (H1, H2, H4–H8) và 11 điểm sẽ thành lỗ (H3, H9–H18) của rà soát đều có test tên chứa mã `H<n>`: `grep -rhoE "h(1[0-8]|[1-9])_" backend/src/test | sort -u` ra đủ 18 mã.
- `grep -rn "MiniApart" frontend/src frontend/index.html backend/src/main/java backend/src/main/resources/templates` chỉ còn tên kỹ thuật được liệt kê ở S6.
- `grep -rn "GOI_CUOC\|GioiHanGoi\|VUOT_GIOI_HAN_GOI\|dungThuDen" backend/src frontend/src` → 0 dòng.

## 4. Rủi ro chung

| Rủi ro | Cách giữ |
|---|---|
| V65 chạy trên DB demo đang có dữ liệu trình diễn | S1 có test chạy V1→V64 + seeder demo rồi V65, đếm hàng trước/sau, kiểm mỗi `NGUOI_DUNG` có đúng một `TAI_KHOAN` cùng id; S7 sao lưu trước khi nâng |
| Test chéo tổ chức chặn nhầm luồng hợp lệ | lượt "cùng tổ chức" trong cùng bộ test (spec §5.4) |
| Dời mật khẩu sang `TAI_KHOAN` làm hỏng đăng nhập và test hiện có | mọi đọc/ghi mật khẩu, khoá, phiên bản nằm trong `auth/NguoiDungRepository.java` (lần kiểm 28/11) → S1 sửa ở đó; đăng nhập SĐT của tài khoản cũ giữ y nguyên |
| Token cũ hết hiệu lực khi lên bản mới | chấp nhận; mọi người đăng nhập lại một lần (ghi trong `deploy/README-ardo.md` ở S7) |
| S1 quá lớn cho một phiên | brief S1 chia 4 bước, mỗi bước test xanh mới sang bước sau; được phép dừng sau bước 2 hoặc 3 và báo phần đã xong |
| Hai stack local trùng cổng | mỗi lô một `-p ardo-sN` và cổng `518N` (quy tắc 6) |
