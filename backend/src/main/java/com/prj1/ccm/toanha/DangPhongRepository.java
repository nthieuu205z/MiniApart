package com.prj1.ccm.toanha;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DangPhongRepository {
    private final JdbcTemplate jdbc;

    public DangPhongRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public boolean toaDangCongKhai(Long toaNhaId) {
        return Boolean.TRUE.equals(jdbc.queryForObject("SELECT dang_cong_khai FROM TOA_NHA WHERE id = ?", Boolean.class, toaNhaId));
    }

    public void datDangCongKhai(Long toaNhaId, boolean bat) {
        jdbc.update("UPDATE TOA_NHA SET dang_cong_khai = ? WHERE id = ?", bat, toaNhaId);
    }

    /** {moTa, tienIch (chuỗi cách nhau dấu phẩy)}. */
    public List<String[]> thongTinPhong(Long phongId) {
        return jdbc.query("SELECT mo_ta, tien_ich FROM PHONG WHERE id = ?", (rs, i) -> new String[]{rs.getString(1), rs.getString(2)}, phongId);
    }

    public void capNhatThongTinPhong(Long phongId, String moTa, String tienIch) {
        jdbc.update("UPDATE PHONG SET mo_ta = ?, tien_ich = ? WHERE id = ?", moTa, tienIch, phongId);
    }
}
