# S7 — Deploy: prod trống + demo trên e2-small, khởi tạo QTHT, email, sao lưu

**Mục tiêu:** `<domain>` chạy prod trống (1 QTHT), `demo.<domain>` chạy dữ liệu mẫu, email gửi thật, sao lưu chạy hằng ngày; cả hai chạy trên VM e2-small hiện có, đo bộ nhớ, thiếu thì nâng cỡ máy (chi phí không phải lo, spec C7).

**Đọc trước:** spec §0 (C5, C7), §7 (khởi tạo QTHT), §8 (DNS email), §10, §11 (H16, khoá); plan §2; `docker-compose.production.yml`, `docker-compose.demo.yml`, `docker-compose.server.yml` (đang đặt `JAVA_TOOL_OPTIONS: "-Xmx640m -XX:+UseSerialGC"`, Postgres `shared_buffers=64MB`, `max_connections=30`), `deploy/Caddyfile`, `deploy/backup.sh`, `deploy/restore-check.sh`, `deploy/init-app-user.sh`.

**Worktree/nhánh** (sau khi S1–S6, S8 đã gộp): `git worktree add ../Ardo-s7 -b saas/s7-deploy saas/spec`.

## Việc
1. Prod: lệnh khởi tạo trên DB trống xoá dữ liệu mẫu của V2 (5 tài khoản + thành viên, 2 toà) khi DB chưa có gì ngoài tổ chức Demo rỗng; `ProductionConfigurationGuard` từ chối chạy prod nếu còn tài khoản mẫu V2 (SĐT `0900000001`, `…02`, `…03`, `…04`, `…06`) `HOAT_DONG` (H16). Khởi tạo QTHT bằng `ARDO_QTHT_EMAIL` (S3).
2. Compose: prod và demo là 2 project, 2 DB, 2 volume ảnh, 2 bộ secret; Caddy một container phục vụ `{$SITE_ADDRESS}` và `demo.{$SITE_ADDRESS}`.
3. Bộ nhớ cho e2-small (2 GB): đặt `JAVA_TOOL_OPTIONS` riêng từng backend (đề xuất prod `-Xmx512m`, demo `-Xmx384m`, giữ `-XX:+UseSerialGC`) và `mem_limit` cho mỗi container để một dịch vụ không kéo sập cả máy; Postgres giữ `shared_buffers=64MB`. Các số này em đặt, đổi được trong `docker-compose.server.yml`.
4. `.env.server.example` (không có giá trị thật): `JWT_SECRET`, `ANH_LINK_SECRET`, `ARDO_EMAIL_PROVIDER`, `ARDO_EMAIL_API_KEY`, `ARDO_EMAIL_FROM`, `ARDO_PUBLIC_URL`, `ARDO_QTHT_EMAIL`, `ARDO_TURNSTILE_SECRET` (tuỳ chọn), `APP_DB_PASSWORD`, `DEMO_PASSWORD`.
5. Caddy: `Referrer-Policy: no-referrer` cho các trang có link/mã (`/xac-thuc-email`, `/dat-lai-mat-khau`, `/tham-gia`), `Strict-Transport-Security`; không log query string.
6. Sao lưu: `backup.sh` chạy cho DB prod + thư mục ảnh prod, giữ 14 bản; cron trên VM; `restore-check.sh` chạy được trên bản mới nhất.
7. Hướng dẫn `deploy/README-ardo.md`: thứ tự lệnh nâng cấp demo (sao lưu → pull → up; mọi người đăng nhập lại một lần vì token đổi dạng), khởi tạo prod, bản ghi DNS cần thêm (A cho 2 tên, SPF/DKIM/DMARC theo nhà cung cấp email), và **mục nâng cỡ máy**: khi nào nâng (mục Nghiệm thu 4) và lệnh `gcloud compute instances stop <vm> --zone <zone> && gcloud compute instances set-machine-type <vm> --zone <zone> --machine-type e2-medium && gcloud compute instances start <vm> --zone <zone>` (máy tắt khoảng 1–2 phút; IP tĩnh giữ nguyên nếu đã đặt tĩnh — kiểm bằng `gcloud compute addresses list`).

## File được sửa
`docker-compose.production.yml`, `docker-compose.demo.yml`, `docker-compose.server.yml`, `deploy/**`, `.env.server.example`, `backend/src/main/java/com/prj1/ccm/config/ProductionConfigurationGuard.java` + test guard. Không đụng code nghiệp vụ. Không chạy lệnh nào trên VM thật (điều phối làm, theo README).

## Test bắt buộc
- Test guard: prod + tài khoản mẫu hoạt động → không khởi động.
- Chạy thử trên máy local bằng compose prod với DB trống: link QTHT in ra log → đặt mật khẩu → đăng nhập → thấy màn Nền tảng; `/tim-phong` trống.
- `restore-check.sh` trên bản sao lưu vừa tạo: thoát 0.

## Nghiệm thu đo được
1. `docker compose … config` hợp lệ cho cả 2 project (dán lệnh).
2. Prod local: `SELECT count(*) FROM TAI_KHOAN` = 1, `SELECT count(*) FROM NGUOI_DUNG` = 1 (thành viên QTHT), `SELECT count(*) FROM TOA_NHA` = 0.
3. Demo local: dữ liệu mẫu đủ như trước S1 (so số toà/phòng/hoá đơn với `docs/presentation-demo-data.md`); 5 vai mẫu đăng nhập bằng SĐT được.
4. Bộ nhớ: chạy prod + demo cùng lúc trên local với đúng `mem_limit`/`-Xmx` của bước 3, đăng nhập và mở 5 màn chính mỗi bên, sau 10 phút chạy `docker stats --no-stream`; ghi bảng RAM từng container và tổng. Tổng > 85% của 2 GB, hoặc có container bị OOM/khởi động lại (`docker inspect -f '{{.State.OOMKilled}} {{.RestartCount}}'`) → ghi rõ "cần nâng e2-medium" trong báo cáo; điều phối chạy lệnh ở README (không cần hỏi duyệt chi).
5. Bước tay cho Chủ tịch liệt kê trong README: DNS, khoá Brevo/Resend.

## Rủi ro
- Nâng demo lên V65 trên dữ liệu đang trình diễn: sao lưu trước, có lệnh khôi phục.
- Đo trên máy local chỉ gần đúng VM; điều phối đo lại `docker stats` trên VM sau khi lên và nâng máy nếu vượt ngưỡng ở mục 4.

**Phụ thuộc:** S1–S6, S8. **Song song:** không (cuối). Không commit, không push, không merge.

## Báo cáo khi xong (≤ 20 dòng)
File đã sửa/tạo · số test backend trước → sau · từng dòng nghiệm thu: lệnh đã chạy + kết quả · bảng RAM · việc chưa làm và lý do.
