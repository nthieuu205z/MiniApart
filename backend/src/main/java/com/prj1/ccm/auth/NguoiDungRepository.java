package com.prj1.ccm.auth;

import com.prj1.ccm.nguoidung.NguoiDung;
import com.prj1.ccm.nguoidung.TrangThaiNguoiDung;
import com.prj1.ccm.nguoidung.VaiTro;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

@Repository
public class NguoiDungRepository {
    private static final String MEMBER_COLS =
            "nd.id, nd.ho_ten, nd.so_dien_thoai, nd.vai_tro, nd.trang_thai, nd.phien_ban_token, nd.nguoi_thue_id, "
                    + "nd.tai_khoan_id, nd.to_chuc_id";
    // nd có thể NULL: tài khoản chưa có thành viên hoạt động nào đăng nhập được, token không chọn tổ chức.
    private static final String LOGIN_COLS = """
            nd.id, COALESCE(nd.ho_ten, tk.ho_ten) AS ho_ten, tk.so_dien_thoai, tk.mat_khau_hash, nd.vai_tro,
            CASE WHEN tk.trang_thai = 'HOAT_DONG' THEN COALESCE(nd.trang_thai, 'HOAT_DONG') ELSE 'BI_KHOA' END AS trang_thai,
            COALESCE(nd.phien_ban_token, 0) AS phien_ban_token, nd.nguoi_thue_id, tk.so_lan_sai, tk.lan_sai_dau_tien, tk.khoa_den,
            tk.id AS tai_khoan_id, nd.to_chuc_id, tk.phien_ban_token AS phien_ban_tai_khoan, tk.email,
            COALESCE(tc.trang_thai = 'BI_KHOA', FALSE) AS to_chuc_bi_khoa""";
    private static final String DANG_NHAP_TU_TAI_KHOAN = """
            FROM TAI_KHOAN tk
            LEFT JOIN NGUOI_DUNG nd ON nd.tai_khoan_id = tk.id AND nd.trang_thai = 'HOAT_DONG'
                 AND (nd.to_chuc_id IS NULL
                      OR EXISTS (SELECT 1 FROM TO_CHUC c WHERE c.id = nd.to_chuc_id AND c.trang_thai = 'HOAT_DONG'))
            LEFT JOIN TO_CHUC tc ON tc.id = nd.to_chuc_id
            """;
    private static final String CHON_THANH_VIEN = " ORDER BY nd.chon_luc DESC NULLS LAST, nd.id LIMIT 1 FOR UPDATE OF tk";
    private final JdbcTemplate jdbcTemplate;

    public NguoiDungRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Tài khoản cũ (email NULL, đăng nhập bằng SĐT) -> thành viên đầu tiên của nó. */
    public Optional<NguoiDung> findBySoDienThoai(String soDienThoai) {
        return jdbcTemplate.query(
                        """
                                SELECT %s
                                FROM NGUOI_DUNG nd JOIN TAI_KHOAN tk ON tk.id = nd.tai_khoan_id
                                WHERE tk.so_dien_thoai = ? AND tk.email IS NULL
                                ORDER BY nd.id
                                LIMIT 1
                                """.formatted(MEMBER_COLS),
                        (resultSet, rowNum) -> toNguoiDung(resultSet),
                        soDienThoai
                )
                .stream()
                .findFirst();
    }

    public Optional<NguoiDung> findById(Long id) {
        return jdbcTemplate.query(
                        "SELECT %s FROM NGUOI_DUNG nd WHERE nd.id = ?".formatted(MEMBER_COLS),
                        (resultSet, rowNum) -> toNguoiDung(resultSet),
                        id
                )
                .stream()
                .findFirst();
    }

    /** Tạo tài khoản cũ (email NULL, SĐT) + thành viên trong tổ chức của nguoiDung.toChucId(); trả id thành viên. */
    public Long insert(NguoiDung nguoiDung) {
        Long taiKhoanId = jdbcTemplate.queryForObject(
                """
                        INSERT INTO TAI_KHOAN(ho_ten, so_dien_thoai, mat_khau_hash, trang_thai)
                        VALUES (?, ?, ?, ?) RETURNING id
                        """,
                Long.class,
                nguoiDung.hoTen(),
                nguoiDung.soDienThoai(),
                nguoiDung.matKhauHash(),
                nguoiDung.trangThai().name()
        );
        return jdbcTemplate.queryForObject(
                """
                        INSERT INTO NGUOI_DUNG(tai_khoan_id, to_chuc_id, ho_ten, so_dien_thoai, vai_tro, trang_thai,
                                               phien_ban_token, nguoi_thue_id)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                        """,
                Long.class,
                taiKhoanId,
                nguoiDung.toChucId(),
                nguoiDung.hoTen(),
                nguoiDung.soDienThoai(),
                nguoiDung.vaiTro().name(),
                nguoiDung.trangThai().name(),
                nguoiDung.phienBanToken(),
                nguoiDung.nguoiThueId()
        );
    }

    /** Khoá đăng nhập "e:<email>" hoặc SĐT (chỉ tài khoản cũ, email NULL) -> tài khoản + thành viên theo spec §2 bước 4. */
    public Optional<NguoiDungDangNhap> findChoDangNhap(String khoa) {
        return khoa.startsWith("e:") ? findByEmailChoDangNhap(khoa.substring(2)) : findBySoDienThoaiChoDangNhap(khoa);
    }

    public Optional<NguoiDungDangNhap> findBySoDienThoaiChoDangNhap(String soDienThoai) {
        return timChoDangNhap("WHERE tk.so_dien_thoai = ? AND tk.email IS NULL", soDienThoai);
    }

    public Optional<NguoiDungDangNhap> findByEmailChoDangNhap(String emailThuong) {
        return timChoDangNhap("WHERE lower(tk.email) = ?", emailThuong);
    }

    public Optional<NguoiDungDangNhap> findChoDangNhapTheoTaiKhoan(Long taiKhoanId) {
        return timChoDangNhap("WHERE tk.id = ?", taiKhoanId);
    }

    private Optional<NguoiDungDangNhap> timChoDangNhap(String where, Object tham) {
        return jdbcTemplate.query("SELECT " + LOGIN_COLS + "\n" + DANG_NHAP_TU_TAI_KHOAN + where + CHON_THANH_VIEN,
                (resultSet, rowNum) -> toNguoiDungDangNhap(resultSet), tham).stream().findFirst();
    }

    public String tenToChuc(Long toChucId) {
        return jdbcTemplate.queryForObject("SELECT ten FROM TO_CHUC WHERE id = ?", String.class, toChucId);
    }

    /** Tài khoản của token (kể cả khi chưa chọn tổ chức): phải còn HOAT_DONG; AuthInterceptor so phiên bản. */
    public Optional<TaiKhoan> findTaiKhoanChoXacThuc(Long taiKhoanId) {
        return jdbcTemplate.query(
                "SELECT id, ho_ten, email, so_dien_thoai, trang_thai, phien_ban_token FROM TAI_KHOAN WHERE id = ?",
                (rs, n) -> new TaiKhoan(rs.getLong("id"), rs.getString("ho_ten"), rs.getString("email"),
                        rs.getString("so_dien_thoai"), rs.getString("trang_thai"), rs.getInt("phien_ban_token")),
                taiKhoanId).stream().findFirst();
    }

    /** Một thành viên + tài khoản + trạng thái tổ chức cho mỗi request (AuthInterceptor). */
    public Optional<NguoiDungDangNhap> findThanhVienChoXacThuc(Long nguoiDungId) {
        return jdbcTemplate.query(
                        """
                                SELECT %s
                                FROM NGUOI_DUNG nd
                                JOIN TAI_KHOAN tk ON tk.id = nd.tai_khoan_id
                                LEFT JOIN TO_CHUC tc ON tc.id = nd.to_chuc_id
                                WHERE nd.id = ?
                                """.formatted(LOGIN_COLS),
                        (resultSet, rowNum) -> toNguoiDungDangNhap(resultSet),
                        nguoiDungId
                )
                .stream()
                .findFirst();
    }

    public void xoaTheoDoiDangNhap(String khoa) {
        jdbcTemplate.update("DELETE FROM LAN_DANG_NHAP_SAI WHERE so_dien_thoai_key = ?", khoa);
        jdbcTemplate.update("DELETE FROM THEO_DOI_DANG_NHAP WHERE so_dien_thoai_key = ?", khoa);
    }

    public void datChonLuc(Long nguoiDungId) {
        jdbcTemplate.update("UPDATE NGUOI_DUNG SET chon_luc = now() WHERE id = ?", nguoiDungId);
    }

    public void taoTheoDoiDangNhapNeuChuaCo(String soDienThoaiKey) {
        jdbcTemplate.update(
                """
                        INSERT INTO THEO_DOI_DANG_NHAP(so_dien_thoai_key, so_lan_sai)
                        VALUES (?, 0)
                        ON CONFLICT (so_dien_thoai_key) DO NOTHING
                        """,
                soDienThoaiKey
        );
    }

    public Optional<TheoDoiDangNhap> findTheoDoiDangNhapChoDangNhap(String soDienThoaiKey) {
        return jdbcTemplate.query(
                        """
                                SELECT so_dien_thoai_key, so_lan_sai, lan_sai_dau_tien, khoa_den
                                FROM THEO_DOI_DANG_NHAP
                                WHERE so_dien_thoai_key = ?
                                FOR UPDATE
                                """,
                        (resultSet, rowNum) -> new TheoDoiDangNhap(
                                resultSet.getString("so_dien_thoai_key"),
                                resultSet.getInt("so_lan_sai"),
                                toInstant(resultSet.getTimestamp("lan_sai_dau_tien")),
                                toInstant(resultSet.getTimestamp("khoa_den"))
                        ),
                        soDienThoaiKey
                )
                .stream()
                .findFirst();
    }

    public void xoaLanDangNhapSaiTruoc(String soDienThoaiKey, Instant mocThoiGian) {
        jdbcTemplate.update(
                "DELETE FROM LAN_DANG_NHAP_SAI WHERE so_dien_thoai_key = ? AND thoi_diem < ?",
                soDienThoaiKey,
                Timestamp.from(mocThoiGian)
        );
    }

    public void ghiNhanLanDangNhapSai(String soDienThoaiKey, Long nguoiDungId, Instant thoiDiem) {
        jdbcTemplate.update(
                "INSERT INTO LAN_DANG_NHAP_SAI(so_dien_thoai_key, nguoi_dung_id, thoi_diem) VALUES (?, ?, ?)",
                soDienThoaiKey,
                nguoiDungId,
                Timestamp.from(thoiDiem)
        );
    }

    public int demLanDangNhapSaiTu(String soDienThoaiKey, Instant mocThoiGian) {
        Integer soLanSai = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM LAN_DANG_NHAP_SAI WHERE so_dien_thoai_key = ? AND thoi_diem >= ?",
                Integer.class,
                soDienThoaiKey,
                Timestamp.from(mocThoiGian)
        );
        return soLanSai == null ? 0 : soLanSai;
    }

    public Instant timLanDangNhapSaiSomNhatTu(String soDienThoaiKey, Instant mocThoiGian) {
        Timestamp thoiDiem = jdbcTemplate.queryForObject(
                "SELECT MIN(thoi_diem) FROM LAN_DANG_NHAP_SAI WHERE so_dien_thoai_key = ? AND thoi_diem >= ?",
                Timestamp.class,
                soDienThoaiKey,
                Timestamp.from(mocThoiGian)
        );
        return toInstant(thoiDiem);
    }

    public void capNhatTheoDoiDangNhap(String soDienThoaiKey, int soLanSai, Instant lanSaiDauTien, Instant khoaDen) {
        jdbcTemplate.update(
                """
                        UPDATE THEO_DOI_DANG_NHAP
                        SET so_lan_sai = ?, lan_sai_dau_tien = ?, khoa_den = ?
                        WHERE so_dien_thoai_key = ?
                        """,
                soLanSai,
                toTimestamp(lanSaiDauTien),
                toTimestamp(khoaDen),
                soDienThoaiKey
        );
    }

    public void capNhatDangNhapSai(Long taiKhoanId, int soLanSai, Instant lanSaiDauTien) {
        jdbcTemplate.update(
                """
                        UPDATE TAI_KHOAN
                        SET so_lan_sai = ?, lan_sai_dau_tien = ?, khoa_den = NULL
                        WHERE id = ?
                        """,
                soLanSai,
                Timestamp.from(lanSaiDauTien),
                taiKhoanId
        );
    }

    public void khoaTamDangNhap(Long taiKhoanId, int soLanSai, Instant lanSaiDauTien, Instant khoaDen) {
        jdbcTemplate.update(
                """
                        UPDATE TAI_KHOAN
                        SET so_lan_sai = ?,
                            lan_sai_dau_tien = ?,
                            khoa_den = ?,
                            phien_ban_token = phien_ban_token + 1
                        WHERE id = ?
                        """,
                soLanSai,
                Timestamp.from(lanSaiDauTien),
                Timestamp.from(khoaDen),
                taiKhoanId
        );
    }

    public void datLaiTrangThaiDangNhap(String soDienThoaiKey, Long taiKhoanId) {
        capNhatTheoDoiDangNhap(soDienThoaiKey, 0, null, null);
        jdbcTemplate.update("DELETE FROM LAN_DANG_NHAP_SAI WHERE so_dien_thoai_key = ?", soDienThoaiKey);
        if (taiKhoanId != null) {
            jdbcTemplate.update(
                    """
                            UPDATE TAI_KHOAN
                            SET so_lan_sai = 0, lan_sai_dau_tien = NULL, khoa_den = NULL
                            WHERE id = ?
                            """,
                    taiKhoanId
            );
        }
    }

    private Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    private NguoiDung toNguoiDung(java.sql.ResultSet resultSet) throws java.sql.SQLException {
        return new NguoiDung(
                resultSet.getLong("id"),
                resultSet.getString("ho_ten"),
                resultSet.getString("so_dien_thoai"),
                null,
                VaiTro.valueOf(resultSet.getString("vai_tro")),
                TrangThaiNguoiDung.valueOf(resultSet.getString("trang_thai")),
                resultSet.getInt("phien_ban_token"),
                resultSet.getObject("nguoi_thue_id", Long.class),
                resultSet.getLong("tai_khoan_id"),
                resultSet.getObject("to_chuc_id", Long.class)
        );
    }

    private NguoiDungDangNhap toNguoiDungDangNhap(java.sql.ResultSet resultSet) throws java.sql.SQLException {
        String vaiTro = resultSet.getString("vai_tro");
        return new NguoiDungDangNhap(
                resultSet.getObject("id", Long.class),
                resultSet.getString("ho_ten"),
                resultSet.getString("so_dien_thoai"),
                resultSet.getString("mat_khau_hash"),
                vaiTro == null ? null : VaiTro.valueOf(vaiTro),
                TrangThaiNguoiDung.valueOf(resultSet.getString("trang_thai")),
                resultSet.getInt("phien_ban_token"),
                resultSet.getObject("nguoi_thue_id", Long.class),
                resultSet.getInt("so_lan_sai"),
                toInstant(resultSet.getTimestamp("lan_sai_dau_tien")),
                toInstant(resultSet.getTimestamp("khoa_den")),
                resultSet.getLong("tai_khoan_id"),
                resultSet.getObject("to_chuc_id", Long.class),
                resultSet.getInt("phien_ban_tai_khoan"),
                resultSet.getString("email"),
                resultSet.getBoolean("to_chuc_bi_khoa")
        );
    }

    private Timestamp toTimestamp(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }
}
