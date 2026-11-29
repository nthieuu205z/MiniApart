# S7 — Deploy: báo cáo

**Nhánh** `saas/s7-deploy` (đã commit, không push/merge). Không ssh/sửa VM; không đụng stack `miniapart-prj1demo`/`miniapart-dacta` (chỉ `pg_dump` đọc từ demo local để diễn tập nâng V64→V68).

## File
- Sửa: `ProductionConfigurationGuard.java` (+test), `application.yml` (+`app.email.cho-phep-log`), `docker-compose.production.yml`, `docker-compose.server.yml`, `deploy/Caddyfile`, `deploy/backup.sh` (giữ 14), `.gitignore` (+`.env.prod`).
- Mới: `config/KhoiTaoProd.java` (+`KhoiTaoProdTest`), `deploy/docker-compose.edge.yml`, `deploy/README-ardo.md`, `.env.server.example`.

## Thiết kế
- 3 project: `ardo-prod`, `miniapart-prj1demo` (giữ tên → giữ DB/ảnh demo), `ardo-edge` (một Caddy), nối bằng mạng ngoài `ardo_edge`; `www` → 301.
- Guard prod: từ chối nếu còn tài khoản mẫu V2 `HOAT_DONG`; `provider=log` chỉ chạy khi `ARDO_CHO_PHEP_EMAIL_LOG=true` (cảnh báo `!!!` mỗi lần khởi động), không cờ thì dừng.
- `KhoiTaoProd`: DB prod "trinh nguyên" (chỉ V2 + tổ chức demo rỗng) → xoá dữ liệu mẫu V2 + tổ chức demo trước guard/khởi tạo QTHT; có thêm gì khác thì không xoá.
- RAM: prod backend `-Xmx512m`/`mem_limit 720m`; demo `-Xmx384m`/`600m`; Postgres `192m` ×2; nginx `32m` ×2; Caddy `64m`.

## Test (backend)
- Trước: 836 xanh. Lớp liên quan sau: `ProductionConfigurationGuardTest` 6, `KhoiTaoProdTest` 1, `TachToChucIntegrationTest` 4 — 0 lỗi. Toàn bộ: **839 chạy, 0 lỗi, 7 skip (như trước)** (836 → 839: +2 guard, +1 KhoiTaoProd).

## Nghiệm thu
1. `docker compose … config` hợp lệ cho prod (`--env-file .env.prod -f docker-compose.yml -f docker-compose.production.yml`), demo (`-f docker-compose.demo.yml -f docker-compose.server.yml`), edge (`-f deploy/docker-compose.edge.yml`); `caddy validate` = Valid.
2. Prod local (project riêng, Caddy cổng 18443): `TAI_KHOAN=1, NGUOI_DUNG=1, TOA_NHA=0, TO_CHUC=0`; Flyway V68. Link QTHT in log → `POST /api/auth/xac-thuc-email` 200 (dùng lại → 400) → login → `/api/nen-tang/so-lieu` trả số liệu, `/api/nen-tang/to-chuc []`; `/api/public/toa-nha` = `[]`. Không cờ email → backend dừng với thông báo rõ.
3. Demo local (seed mới): 8 toà, 72 phòng, 246 hoá đơn, 70 người dùng, 96 người thuê, 66 hợp đồng (khớp `presentation-demo-data.md`); 5 SĐT mẫu đăng nhập 200 qua Caddy.
4. RAM (prod+demo+Caddy cùng chạy, ~25 phút sau khi lên, 10 phút tải API/trang lặp lại; `docker stats --no-stream`, MiB): demo-backend 241, demo-postgres 57, demo-nginx 8, prod-backend 221, prod-postgres 66, prod-nginx 9, caddy 27 → **tổng 629 (31% của 2 GB)**. Không OOM, restart=0 cả 7 container. **Chưa cần nâng e2-medium theo số local**; điều phối đo lại trên VM (README §3.6; ngưỡng 1740 MiB).
5. Bước tay cho Chủ tịch: README §1 (DNS Resend trên Tenten, API key, dán key qua nút SSH Google, đọc ẩn bằng `read -rs`).
- Sao lưu: `backup once` ×16 → còn 14 bản; `restore-check.sh` trên bản mới nhất thoát 0, đường dẫn sai thoát 1; tar ảnh có file thử.
- Caddy: `/tham-gia`, `/xac-thuc-email`, `/dat-lai-mat-khau` → `Referrer-Policy: no-referrer`; HSTS mọi trang; request `?ma=SECRETQUERY123` không xuất hiện trong log; `www…/tim-phong?a=1` → 301 `lumor.id.vn/tim-phong?a=1`.
- Diễn tập nâng demo: `pg_dump` demo local V64 → restore vào project riêng → Flyway lên V68; toà/hoá đơn/người dùng giữ nguyên (8/246/70), `NGUOI_DUNG` ↔ `TAI_KHOAN` cùng id 70/70, đăng nhập 200.

## Phát hiện / việc điều phối cần biết
- **`DEMO_REFERENCE_DATE`**: nếu không ghim, seeder so ngày hôm nay với ngày seed lưu trong DB, lệch thì backend demo không lên (tái hiện khi diễn tập; comment cũ trong `server.yml` sai). README §3.1 có lệnh lấy ngày từ DB và ghi vào `.env.server` — phải làm trước khi `up`.
- Chưa kiểm trên VM: cron demo cũ `/etc/cron.d/miniapart-backup`, tên volume ảnh demo (README dùng `miniapart-prj1demo_demo_attachments`), Let's Encrypt/DNS, `docker compose` bản trên VM hỗ trợ `!reset`/`mem_limit` (đã dùng `!reset` từ trước).
- Cert Caddy cũ nằm ở volume project demo; Caddy mới cấp lại.
- Chưa có UI screenshot (S7 không đổi UI); chưa chạy frontend test (không đổi frontend).
