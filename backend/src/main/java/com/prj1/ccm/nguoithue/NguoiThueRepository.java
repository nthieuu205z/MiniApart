package com.prj1.ccm.nguoithue;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public class NguoiThueRepository {
    private final JdbcTemplate jdbcTemplate;

    public NguoiThueRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<NguoiThue> findAllTrongPhamVi(Long nguoiDungId) {
        return jdbcTemplate.query(
                cauLenhCoBan() + dieuKienNguoiThueTrongPhamVi() + " ORDER BY nt.ho_ten, nt.id",
                (resultSet, rowNum) -> mapNguoiThue(resultSet),
                nguoiDungId,
                nguoiDungId
        );
    }

    public List<NguoiThue> searchTrongPhamVi(String q, Long nguoiDungId) {
        String tenPattern = "%" + q.trim().toLowerCase() + "%";
        String soDienThoaiPattern = "%" + q.replaceAll("\\s+", "") + "%";
        return jdbcTemplate.query(
                cauLenhCoBan()
                        + dieuKienNguoiThueTrongPhamVi()
                        + """
                           AND (LOWER(nt.ho_ten) LIKE ?
                                OR nt.so_dien_thoai LIKE ?)
                           ORDER BY nt.ho_ten, nt.id
                           """,
                (resultSet, rowNum) -> mapNguoiThue(resultSet),
                nguoiDungId,
                nguoiDungId,
                tenPattern,
                soDienThoaiPattern
        );
    }

    public Optional<NguoiThue> findById(Long id) {
        return jdbcTemplate.query(
                        cauLenhCoBan() + " WHERE id = ?",
                        (resultSet, rowNum) -> mapNguoiThue(resultSet),
                        id
                )
                .stream()
                .findFirst();
    }

    public Long insert(NguoiThue nguoiThue, Long toChucId) {
        return jdbcTemplate.queryForObject(
                """
                        INSERT INTO NGUOI_THUE(to_chuc_id, ho_ten, ngay_sinh, so_dien_thoai, so_giay_to, que_quan, trang_thai_luu_tru,
                                               loai_giay_to, ngay_cap_giay_to, noi_cap_giay_to, dia_chi_thuong_tru, dia_chi_lien_he, email)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        RETURNING id
                        """,
                Long.class,
                toChucId,
                nguoiThue.hoTen(),
                java.sql.Date.valueOf(nguoiThue.ngaySinh()),
                nguoiThue.soDienThoai(),
                nguoiThue.soGiayTo(),
                nguoiThue.queQuan(),
                nguoiThue.trangThaiLuuTru(),
                nguoiThue.loaiGiayTo() != null ? nguoiThue.loaiGiayTo() : "CCCD",
                nguoiThue.ngayCapGiayTo() != null ? java.sql.Date.valueOf(nguoiThue.ngayCapGiayTo()) : null,
                nguoiThue.noiCapGiayTo(),
                nguoiThue.diaChiThuongTru(),
                nguoiThue.diaChiLienHe(),
                nguoiThue.email()
        );
    }

    public void update(NguoiThue nguoiThue) {
        jdbcTemplate.update(
                """
                        UPDATE NGUOI_THUE
                        SET ho_ten = ?,
                            ngay_sinh = ?,
                            so_dien_thoai = ?,
                            so_giay_to = ?,
                            que_quan = ?,
                            loai_giay_to = ?,
                            ngay_cap_giay_to = ?,
                            noi_cap_giay_to = ?,
                            dia_chi_thuong_tru = ?,
                            dia_chi_lien_he = ?,
                            email = ?
                        WHERE id = ?
                        """,
                nguoiThue.hoTen(),
                java.sql.Date.valueOf(nguoiThue.ngaySinh()),
                nguoiThue.soDienThoai(),
                nguoiThue.soGiayTo(),
                nguoiThue.queQuan(),
                nguoiThue.loaiGiayTo() != null ? nguoiThue.loaiGiayTo() : "CCCD",
                nguoiThue.ngayCapGiayTo() != null ? java.sql.Date.valueOf(nguoiThue.ngayCapGiayTo()) : null,
                nguoiThue.noiCapGiayTo(),
                nguoiThue.diaChiThuongTru(),
                nguoiThue.diaChiLienHe(),
                nguoiThue.email(),
                nguoiThue.id()
        );
    }

    /** H8: chỉ so trong tổ chức, không dò được hồ sơ ở tổ chức khác. */
    public boolean existsBySoGiayToExceptId(String soGiayTo, Long nguoiThueId, Long toChucId) {
        Integer soLuong = jdbcTemplate.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM NGUOI_THUE
                        WHERE so_giay_to = ?
                          AND to_chuc_id = ?
                          AND (? IS NULL OR id <> ?)
                        """,
                Integer.class,
                soGiayTo,
                toChucId,
                nguoiThueId,
                nguoiThueId
        );
        return soLuong != null && soLuong > 0;
    }

    /** H5/H6: gắn hồ sơ người thuê vào hợp đồng/người ở cùng chỉ khi hồ sơ cùng tổ chức, không thì 404. */
    public void kiemTraThuocToChuc(Long nguoiThueId, Long toChucId) {
        Boolean khop = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM NGUOI_THUE WHERE id = ? AND to_chuc_id IS NOT DISTINCT FROM ?)",
                Boolean.class,
                nguoiThueId,
                toChucId
        );
        if (!Boolean.TRUE.equals(khop)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
    }

    /** Hồ sơ của tổ chức khác -> 404 (spec E5); không có hồ sơ thì để logic phía sau xử lý. */
    private void kiemTraCungToChucHoSo(Long nguoiDungId, Long nguoiThueId) {
        Boolean khacToChuc = jdbcTemplate.queryForObject(
                """
                        SELECT EXISTS (
                            SELECT 1 FROM NGUOI_THUE nt
                            WHERE nt.id = ?
                              AND nt.to_chuc_id IS DISTINCT FROM (SELECT m.to_chuc_id FROM NGUOI_DUNG m WHERE m.id = ?)
                        )
                        """,
                Boolean.class,
                nguoiThueId,
                nguoiDungId
        );
        if (Boolean.TRUE.equals(khacToChuc)) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND);
        }
    }

    public boolean coNguoiThueTrongPhamVi(Long nguoiDungId, Long nguoiThueId) {
        kiemTraCungToChucHoSo(nguoiDungId, nguoiThueId);
        Boolean trongPhamVi = jdbcTemplate.queryForObject(
                """
                        SELECT EXISTS (
                                   SELECT 1
                                   FROM NGUOI_THUE nt
                                   WHERE nt.id = ?
                               )
                               AND (
                                   NOT EXISTS (
                                       SELECT 1
                                       FROM HOP_DONG hd_chua_gan
                                       WHERE hd_chua_gan.nguoi_thue_id = ?
                                   )
                                   OR EXISTS (
                                       SELECT 1
                                       FROM HOP_DONG hd
                                       JOIN PHONG p ON p.id = hd.phong_id
                                       JOIN PHAN_QUYEN_TOA pqt ON pqt.toa_nha_id = p.toa_nha_id
                                       WHERE hd.nguoi_thue_id = ?
                                         AND pqt.nguoi_dung_id = ?
                                   )
                               )
                        """,
                Boolean.class,
                nguoiThueId,
                nguoiThueId,
                nguoiThueId,
                nguoiDungId
        );
        return Boolean.TRUE.equals(trongPhamVi);
    }

    public boolean coNguoiThueTrongToaDuocPhanCong(Long nguoiDungId, Long nguoiThueId) {
        kiemTraCungToChucHoSo(nguoiDungId, nguoiThueId);
        Boolean trongToaDuocPhanCong = jdbcTemplate.queryForObject(
                """
                        SELECT EXISTS (
                            SELECT 1
                            FROM HOP_DONG hd
                            JOIN PHONG p ON p.id = hd.phong_id
                            JOIN PHAN_QUYEN_TOA pqt ON pqt.toa_nha_id = p.toa_nha_id
                            WHERE hd.nguoi_thue_id = ?
                              AND pqt.nguoi_dung_id = ?
                        )
                        """,
                Boolean.class,
                nguoiThueId,
                nguoiDungId
        );
        return Boolean.TRUE.equals(trongToaDuocPhanCong);
    }

    private String cauLenhCoBan() {
        return """
                SELECT nt.id, nt.ho_ten, nt.ngay_sinh, nt.so_dien_thoai, nt.so_giay_to, nt.que_quan, nt.trang_thai_luu_tru,
                       nt.loai_giay_to, nt.ngay_cap_giay_to, nt.noi_cap_giay_to, nt.dia_chi_thuong_tru, nt.dia_chi_lien_he, nt.email
                FROM NGUOI_THUE nt
                """;
    }

    private String dieuKienNguoiThueTrongPhamVi() {
        return """
                WHERE nt.to_chuc_id = (SELECT m.to_chuc_id FROM NGUOI_DUNG m WHERE m.id = ?)
                AND (NOT EXISTS (
                    SELECT 1
                    FROM HOP_DONG hd_chua_gan
                    WHERE hd_chua_gan.nguoi_thue_id = nt.id
                )
                OR EXISTS (
                    SELECT 1
                    FROM HOP_DONG hd
                    JOIN PHONG p ON p.id = hd.phong_id
                    JOIN PHAN_QUYEN_TOA pqt ON pqt.toa_nha_id = p.toa_nha_id
                    WHERE hd.nguoi_thue_id = nt.id
                      AND pqt.nguoi_dung_id = ?
                ))
                """;
    }

    private NguoiThue mapNguoiThue(ResultSet resultSet) throws SQLException {
        LocalDate ngaySinh = resultSet.getDate("ngay_sinh").toLocalDate();
        java.sql.Date ngayCap = resultSet.getDate("ngay_cap_giay_to");
        return new NguoiThue(
                resultSet.getLong("id"),
                resultSet.getString("ho_ten"),
                ngaySinh,
                resultSet.getString("so_dien_thoai"),
                resultSet.getString("so_giay_to"),
                resultSet.getString("que_quan"),
                resultSet.getString("trang_thai_luu_tru"),
                resultSet.getString("loai_giay_to"),
                ngayCap != null ? ngayCap.toLocalDate() : null,
                resultSet.getString("noi_cap_giay_to"),
                resultSet.getString("dia_chi_thuong_tru"),
                resultSet.getString("dia_chi_lien_he"),
                resultSet.getString("email")
        );
    }
}
