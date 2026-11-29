package com.prj1.ccm.auth;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Thao tác trên TAI_KHOAN dành cho luồng đăng ký / xác thực email / đặt lại mật khẩu / chuyển tổ chức. */
@Repository
public class TaiKhoanRepository {
    public record Hang(long id, String hoTen, String email, String trangThai) {
    }

    /** Một thành viên của tài khoản, kèm tổ chức (toChucId null = thành viên QTHT). */
    public record ThanhVien(long nguoiDungId, Long toChucId, String tenToChuc, String vaiTro, String trangThai,
                            boolean toChucBiKhoa, String nguoiMoi) {
    }

    private final JdbcTemplate jdbc;

    public TaiKhoanRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<Hang> timTheoEmailKhoa(String emailThuong) {
        return jdbc.query("SELECT id, ho_ten, email, trang_thai FROM TAI_KHOAN WHERE lower(email) = ? FOR UPDATE",
                (rs, n) -> new Hang(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)), emailThuong).stream().findFirst();
    }

    /** Trả id nếu tạo được; rỗng nếu email vừa bị người khác tạo (đua nhau). */
    public Optional<Long> taoChoXacThuc(String hoTen, String emailThuong, String soDienThoai) {
        return jdbc.query("""
                INSERT INTO TAI_KHOAN(ho_ten, email, so_dien_thoai, trang_thai) VALUES (?, ?, ?, 'CHO_XAC_THUC')
                ON CONFLICT (lower(email)) WHERE email IS NOT NULL DO NOTHING RETURNING id
                """, (rs, n) -> rs.getLong(1), hoTen, emailThuong, soDienThoai).stream().findFirst();
    }

    /** CHO_XAC_THUC -> HOAT_DONG kèm mật khẩu; false nếu tài khoản không còn ở trạng thái chờ. */
    public boolean kichHoat(long id, String matKhauHash, Instant now) {
        return jdbc.update("""
                UPDATE TAI_KHOAN SET mat_khau_hash = ?, trang_thai = 'HOAT_DONG', email_xac_thuc_luc = ?
                WHERE id = ? AND trang_thai = 'CHO_XAC_THUC'
                """, matKhauHash, Timestamp.from(now), id) == 1;
    }

    public Optional<Hang> timHoatDongTheoEmail(String emailThuong) {
        return jdbc.query("SELECT id, ho_ten, email, trang_thai FROM TAI_KHOAN WHERE lower(email) = ? AND trang_thai = 'HOAT_DONG'",
                (rs, n) -> new Hang(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)), emailThuong).stream().findFirst();
    }

    public Optional<Hang> timTheoId(long id) {
        return jdbc.query("SELECT id, ho_ten, email, trang_thai FROM TAI_KHOAN WHERE id = ?",
                (rs, n) -> new Hang(rs.getLong(1), rs.getString(2), rs.getString(3), rs.getString(4)), id).stream().findFirst();
    }

    /** Đổi mật khẩu, tăng phiên bản (đăng xuất mọi tổ chức), xoá khoá đăng nhập sai. false nếu tài khoản không HOAT_DONG. */
    public boolean datMatKhau(long id, String matKhauHash) {
        return jdbc.update("""
                UPDATE TAI_KHOAN SET mat_khau_hash = ?, phien_ban_token = phien_ban_token + 1,
                       so_lan_sai = 0, lan_sai_dau_tien = NULL, khoa_den = NULL
                WHERE id = ? AND trang_thai = 'HOAT_DONG'
                """, matKhauHash, id) == 1;
    }

    /** Khoá theo dõi đăng nhập của tài khoản: "e:<email>" hoặc SĐT (tài khoản cũ, email NULL). */
    public String khoaDangNhapCua(long id) {
        return jdbc.queryForObject("SELECT CASE WHEN email IS NOT NULL THEN 'e:' || lower(email) ELSE so_dien_thoai END FROM TAI_KHOAN WHERE id = ?",
                String.class, id);
    }

    public List<ThanhVien> thanhVienCua(long taiKhoanId) {
        return jdbc.query("""
                SELECT nd.id, nd.to_chuc_id, tc.ten, nd.vai_tro, nd.trang_thai,
                       COALESCE(tc.trang_thai = 'BI_KHOA', FALSE), moi.ho_ten
                FROM NGUOI_DUNG nd
                LEFT JOIN TO_CHUC tc ON tc.id = nd.to_chuc_id
                LEFT JOIN NGUOI_DUNG moi ON moi.id = nd.moi_boi_id
                WHERE nd.tai_khoan_id = ? ORDER BY nd.id
                """, (rs, n) -> new ThanhVien(rs.getLong(1), rs.getObject(2, Long.class), rs.getString(3), rs.getString(4),
                rs.getString(5), rs.getBoolean(6), rs.getString(7)), taiKhoanId);
    }

    /** Chọn thành viên để chuyển: của chính tài khoản, HOAT_DONG, tổ chức HOAT_DONG (hoặc thành viên QTHT). */
    public boolean chuyenDuoc(long taiKhoanId, long nguoiDungId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM NGUOI_DUNG nd LEFT JOIN TO_CHUC tc ON tc.id = nd.to_chuc_id
                               WHERE nd.id = ? AND nd.tai_khoan_id = ? AND nd.trang_thai = 'HOAT_DONG'
                                 AND (nd.to_chuc_id IS NULL OR tc.trang_thai = 'HOAT_DONG'))
                """, Boolean.class, nguoiDungId, taiKhoanId));
    }

    /** Dọn đăng ký bỏ dở: CHO_XAC_THUC quá hạn và chưa có thành viên nào (giữ tài khoản QTHT vừa khởi tạo). */
    public int donChoXacThucQuaHan(Instant truoc) {
        String quaHan = "tk.trang_thai = 'CHO_XAC_THUC' AND tk.tao_luc < ? AND NOT EXISTS (SELECT 1 FROM NGUOI_DUNG nd WHERE nd.tai_khoan_id = tk.id)";
        jdbc.update("DELETE FROM LAN_DANG_NHAP_SAI WHERE nguoi_dung_id IN (SELECT tk.id FROM TAI_KHOAN tk WHERE " + quaHan + ")",
                Timestamp.from(truoc));
        return jdbc.update("DELETE FROM TAI_KHOAN tk WHERE " + quaHan, Timestamp.from(truoc));
    }
}
