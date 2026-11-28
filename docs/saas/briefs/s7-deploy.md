# S7 — Deploy: prod trống + demo, khởi tạo QTHT, email, sao lưu

**Mục tiêu:** `<domain>` chạy prod trống (1 QTHT), `demo.<domain>` chạy dữ liệu mẫu, email gửi thật, sao lưu chạy hằng ngày.

**Đọc trước:** spec §6 (khởi tạo QTHT), §8 (DNS email), §10, §11 (H16, khoá); `docker-compose.production.yml`, `docker-compose.demo.yml`, `docker-compose.server.yml`, `deploy/Caddyfile`, `deploy/backup.sh`, `deploy/restore-check.sh`, `deploy/init-app-user.sh`.

## Việc
1. Prod: lệnh khởi tạo trên DB trống xoá dữ liệu mẫu của V2 (5 tài khoản, 2 toà) khi DB chưa có tổ chức nào ngoài Demo rỗng; `ProductionConfigurationGuard` từ chối chạy prod nếu còn tài khoản mẫu của V2 (`0900000001`, `…02`, `…03`, `…04`, `…06`) hoạt động (H16).
2. Compose: prod và demo là 2 project, 2 DB, 2 volume ảnh, 2 bộ secret; Caddy một container phục vụ `{$SITE_ADDRESS}` và `demo.{$SITE_ADDRESS}`.
3. `.env.server.example` (không có giá trị thật): `JWT_SECRET`, `ANH_LINK_SECRET`, `ARDO_EMAIL_PROVIDER`, `ARDO_EMAIL_API_KEY`, `ARDO_EMAIL_FROM`, `ARDO_PUBLIC_URL`, `ARDO_QTHT_EMAIL`, `ARDO_TURNSTILE_SECRET` (tuỳ chọn), `APP_DB_PASSWORD`, `DEMO_PASSWORD`.
4. Caddy: header `Referrer-Policy: no-referrer` cho các trang có link (spec §3), `Strict-Transport-Security`; không log query string.
5. Sao lưu: `backup.sh` chạy cho DB prod + thư mục ảnh prod, giữ 14 bản; cron trên VM; `restore-check.sh` chạy được trên bản mới nhất.
6. Hướng dẫn `deploy/README-ardo.md`: thứ tự lệnh nâng cấp demo (sao lưu → pull → up), khởi tạo prod, bản ghi DNS cần thêm (A cho 2 tên, SPF/DKIM/DMARC theo nhà cung cấp email).

## File được sửa
`docker-compose.production.yml`, `docker-compose.demo.yml`, `docker-compose.server.yml`, `deploy/**`, `.env.server.example`, `backend/src/main/java/com/prj1/ccm/config/ProductionConfigurationGuard.java` + test guard. Không đụng code nghiệp vụ.

## Test bắt buộc
- Test guard: prod + tài khoản mẫu hoạt động → không khởi động.
- Chạy thử trên máy local bằng compose prod với DB trống: đăng nhập QTHT bằng link in ra log; `/tim-phong` trống.
- `restore-check.sh` trên bản sao lưu vừa tạo: thoát 0.

## Nghiệm thu đo được
1. `docker compose … config` hợp lệ cho cả 2 project (dán lệnh).
2. Prod local: `SELECT count(*) FROM NGUOI_DUNG` = 1 (QTHT), `SELECT count(*) FROM TOA_NHA` = 0.
3. Demo local: dữ liệu mẫu đủ như trước S1 (so số toà/phòng/hoá đơn với `docs/presentation-demo-data.md`).
4. Bước tay cho Chủ tịch liệt kê trong README (DNS, khoá Brevo/Resend, tạo VM nếu đổi cỡ máy).

## Rủi ro
- e2-small (2 GB RAM) chạy 2 backend Java + 2 Postgres có thể thiếu RAM → đo `docker stats` sau 10 phút chạy, ghi vào báo cáo; vượt 85% thì báo (câu hỏi 3 ở README).
- Nâng demo lên V65 trên dữ liệu đang trình diễn: sao lưu trước, có lệnh khôi phục.

**Phụ thuộc:** S1–S6, S8, S9. **Song song:** không (cuối).

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend/frontend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · việc chưa làm và lý do. Không commit, không push.
