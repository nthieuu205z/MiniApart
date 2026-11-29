package com.prj1.ccm.support;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.concurrent.atomic.AtomicLong;

/** Fixture dùng chung: một TAI_KHOAN (người) + một hàng NGUOI_DUNG (thành viên) trong tổ chức. */
public final class TaiKhoanThu {
    private static final AtomicLong SO = new AtomicLong(100_000);

    private TaiKhoanThu() {
    }

    /** Tài khoản cũ (đăng nhập bằng SĐT) + thành viên đầu tiên; trả id thành viên. */
    public static long tao(JdbcTemplate jdbc, String vaiTro, Long toChucId) {
        return tao(jdbc, vaiTro, toChucId, "placeholder", null);
    }

    public static long tao(JdbcTemplate jdbc, String vaiTro, Long toChucId, String matKhauHash, Long nguoiThueId) {
        String sdt = "0977" + SO.incrementAndGet();
        return them(jdbc, taoTaiKhoan(jdbc, vaiTro + " " + sdt, sdt, matKhauHash), vaiTro, toChucId, nguoiThueId);
    }

    public static long taoTaiKhoan(JdbcTemplate jdbc, String hoTen, String sdt, String matKhauHash) {
        return jdbc.queryForObject(
                "INSERT INTO TAI_KHOAN(ho_ten, so_dien_thoai, mat_khau_hash, trang_thai) VALUES (?, ?, ?, 'HOAT_DONG') RETURNING id",
                Long.class, hoTen, sdt, matKhauHash);
    }

    /** Tài khoản mới (có email đã xác thực, mật khẩu băm cho trước), chưa thuộc tổ chức nào; trả id. */
    public static long taoTaiKhoanEmail(JdbcTemplate jdbc, String hoTen, String email, String matKhauHash) {
        return jdbc.queryForObject(
                "INSERT INTO TAI_KHOAN(ho_ten, email, email_xac_thuc_luc, mat_khau_hash, trang_thai) VALUES (?, ?, now(), ?, 'HOAT_DONG') RETURNING id",
                Long.class, hoTen, email, matKhauHash);
    }

    /** Thêm một thành viên cho tài khoản đã có (tài khoản hai nơi). */
    public static long them(JdbcTemplate jdbc, long taiKhoanId, String vaiTro, Long toChucId, Long nguoiThueId) {
        return jdbc.queryForObject(
                """
                INSERT INTO NGUOI_DUNG(tai_khoan_id, ho_ten, so_dien_thoai, vai_tro, trang_thai, to_chuc_id, nguoi_thue_id)
                SELECT id, ho_ten, so_dien_thoai, ?, 'HOAT_DONG', ?, ? FROM TAI_KHOAN WHERE id = ?
                RETURNING id
                """,
                Long.class, vaiTro, toChucId, nguoiThueId, taiKhoanId);
    }

    /** Tổng quát cho fixture cũ: id null = tự sinh; tài khoản và thành viên cùng id khi id cho trước; tổ chức Demo (QTHT: không). */
    public static long tao(JdbcTemplate jdbc, Long id, String hoTen, String sdt, String matKhauHash, String vaiTro,
                           String trangThai, int phienBanToken, int soLanSai, java.sql.Timestamp lanSaiDauTien,
                           java.sql.Timestamp khoaDen, Long nguoiThueId) {
        long taiKhoan = jdbc.queryForObject(
                """
                INSERT INTO TAI_KHOAN(id, ho_ten, so_dien_thoai, mat_khau_hash, trang_thai, so_lan_sai, lan_sai_dau_tien, khoa_den)
                VALUES (COALESCE(?, nextval(pg_get_serial_sequence('tai_khoan', 'id'))), ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """,
                Long.class, id, hoTen, sdt, matKhauHash, trangThai, soLanSai, lanSaiDauTien, khoaDen);
        return jdbc.queryForObject(
                """
                INSERT INTO NGUOI_DUNG(id, tai_khoan_id, ho_ten, so_dien_thoai, vai_tro, trang_thai, phien_ban_token, nguoi_thue_id, to_chuc_id)
                VALUES (COALESCE(?, nextval(pg_get_serial_sequence('nguoi_dung', 'id'))), ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """,
                Long.class, id, taiKhoan, hoTen, sdt, vaiTro, trangThai, phienBanToken, nguoiThueId,
                "QTHT".equals(vaiTro) ? null : 1L);
    }

    /** Fixture ngắn: thành viên Demo, mật khẩu cho trước. */
    public static long tao(JdbcTemplate jdbc, String hoTen, String sdt, String matKhauHash, String vaiTro,
                           String trangThai, Long nguoiThueId) {
        return tao(jdbc, null, hoTen, sdt, matKhauHash, vaiTro, trangThai, 0, 0, null, null, nguoiThueId);
    }

    public static String soDienThoai(JdbcTemplate jdbc, long taiKhoanId) {
        return jdbc.queryForObject("SELECT so_dien_thoai FROM TAI_KHOAN WHERE id = ?", String.class, taiKhoanId);
    }

    public static long taiKhoanCua(JdbcTemplate jdbc, long nguoiDungId) {
        return jdbc.queryForObject("SELECT tai_khoan_id FROM NGUOI_DUNG WHERE id = ?", Long.class, nguoiDungId);
    }
}
