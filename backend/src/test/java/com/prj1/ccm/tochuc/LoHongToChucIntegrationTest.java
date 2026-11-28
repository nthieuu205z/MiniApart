package com.prj1.ccm.tochuc;

import com.prj1.ccm.auth.PasswordHasher;
import com.prj1.ccm.support.TaiKhoanThu;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;
import com.prj1.ccm.auth.JwtTokenService;
import com.prj1.ccm.auth.NguoiDungDangNhap;
import com.prj1.ccm.auth.NguoiDungRepository;
import org.springframework.dao.DataAccessException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Các lỗ hổng phạm vi đã rà (docs/saas/01 §3-§4). Tổ chức A = "Demo" (id 1, người dùng mẫu V2 id 2..5);
 * tổ chức B tạo trong từng test. Tên test bắt đầu bằng mã H.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class LoHongToChucIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new com.prj1.ccm.support.TestPostgres("postgres:17-alpine");

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired PasswordHasher hasher;
    @Autowired JwtTokenService tokens;
    @Autowired NguoiDungRepository thanhVien;

    @DynamicPropertySource
    static void ds(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    // ---- H1, H2: báo giá / thanh toán thợ chỉ cho thợ được giao hoặc nhân viên có quyền toà ----

    @Test
    void h1_nguoiThueVaThoKhacKhongDocDuocBaoGiaCuaYeuCau() throws Exception {
        long yeuCau = themYeuCau(themPhong(1L));
        for (long nguoiDungId : new long[]{5L, 4L}) {
            mockMvc.perform(get("/api/yeu-cau-sua-chua/" + yeuCau + "/bao-gia")
                            .header("Authorization", "Bearer " + dangNhapMau(nguoiDungId)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void h2_nguoiThueVaThoKhacKhongDocDuocThanhToanTho() throws Exception {
        long yeuCau = themYeuCau(themPhong(1L));
        for (long nguoiDungId : new long[]{5L, 4L}) {
            mockMvc.perform(get("/api/yeu-cau-sua-chua/" + yeuCau + "/thanh-toan-tho")
                            .header("Authorization", "Bearer " + dangNhapMau(nguoiDungId)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void h1_quanLyKhongCoQuyenToaKhongDocDuocBaoGia_vaNhanVienCoQuyenToaDocDuoc() throws Exception {
        long yeuCauToaB = themYeuCau(themPhong(2L));
        mockMvc.perform(get("/api/yeu-cau-sua-chua/" + yeuCauToaB + "/bao-gia")
                        .header("Authorization", "Bearer " + dangNhapMau(3L)))
                .andExpect(status().isForbidden());
        long yeuCauToaA = themYeuCau(themPhong(1L));
        mockMvc.perform(get("/api/yeu-cau-sua-chua/" + yeuCauToaA + "/bao-gia")
                        .header("Authorization", "Bearer " + dangNhapMau(3L)))
                .andExpect(status().isOk());
    }

    // ---- H7: xoá đơn giá phòng phải khớp phòng ----

    @Test
    void h7_khongXoaDuocDonGiaPhongCuaToaKhacQuaPhongCuaMinh() throws Exception {
        long phongA = themPhong(1L);
        long phongToaKhac = themPhong(2L);
        long dichVuToaKhac = jdbc.queryForObject(
                "INSERT INTO DICH_VU (toa_nha_id, ten, cach_tinh, che_do_gia, don_vi, la_dien, dang_su_dung) "
                        + "VALUES (2, 'Dien H7', 'CO_DINH', 'CO_DINH', 'thang', FALSE, TRUE) RETURNING id", Long.class);
        long bangGiaToaKhac = jdbc.queryForObject(
                "INSERT INTO BANG_GIA_PHONG (phong_id, dich_vu_id, don_gia, ngay_hieu_luc, nguoi_tao_id) "
                        + "VALUES (?, ?, 1000, DATE '2040-01-01', 2) RETURNING id", Long.class, phongToaKhac, dichVuToaKhac);

        mockMvc.perform(delete("/api/phong/" + phongA + "/bang-gia/" + bangGiaToaKhac)
                        .header("Authorization", "Bearer " + dangNhapMau(3L)))
                .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM BANG_GIA_PHONG WHERE id = ?", Integer.class, bangGiaToaKhac))
                .isEqualTo(1);
    }

    // ---- H4, H5, H6, H8: hồ sơ người thuê thuộc đúng một tổ chức ----

    @Test
    void h4_quanLyToChucBKhongThayVaKhongSuaDuocHoSoChuaCoHopDongCuaToChucA() throws Exception {
        B b = toChucB();
        long hoSoA = themNguoiThue(1L, "H4" + UUID.randomUUID().toString().substring(0, 8));
        mockMvc.perform(get("/api/nguoi-thue/" + hoSoA).header("Authorization", "Bearer " + b.quanLyToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/nguoi-thue").header("Authorization", "Bearer " + b.quanLyToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + hoSoA + ")]").isEmpty());
        mockMvc.perform(get("/api/nguoi-thue/" + hoSoA + "/ghi-chu").header("Authorization", "Bearer " + b.quanLyToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void h5_khongTaoDuocHopDongVoiHoSoNguoiThueCuaToChucKhac() throws Exception {
        B b = toChucB();
        long hoSoA = themNguoiThue(1L, "H5" + UUID.randomUUID().toString().substring(0, 8));
        mockMvc.perform(post("/api/hop-dong").header("Authorization", "Bearer " + b.quanLyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(hopDongJson(b.phongId, hoSoA)))
                .andExpect(status().isNotFound());
    }

    @Test
    void h6_khongThemNguoiOCungLaHoSoCuaToChucKhac() throws Exception {
        B b = toChucB();
        long hoSoA = themNguoiThue(1L, "H6" + UUID.randomUUID().toString().substring(0, 8));
        long hoSoB = themNguoiThue(b.toChucId, "H6B" + UUID.randomUUID().toString().substring(0, 8));
        long hopDongB = themHopDong(b.phongId, hoSoB);
        mockMvc.perform(post("/api/hop-dong/" + hopDongB + "/nguoi-o-cung").header("Authorization", "Bearer " + b.quanLyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nguoiThueId\":" + hoSoA + ",\"quanHe\":\"Ban\",\"tuNgay\":\"2040-03-01\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void h8_canhBaoTrungSoGiayToChiSoTrongToChucCuaMinh() throws Exception {
        B b = toChucB();
        String soGiayTo = "H8" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        themNguoiThue(1L, soGiayTo);
        mockMvc.perform(post("/api/nguoi-thue").header("Authorization", "Bearer " + b.quanLyToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"hoTen":"Nguoi H8","ngaySinh":"1998-05-20","soDienThoai":"0907777008",
                                 "soGiayTo":"%s","queQuan":"Nam Dinh"}
                                """.formatted(soGiayTo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.canhBao").isEmpty());
    }

    // ---- H9, H11, H12, H18 ----

    @Test
    void h9_haiTaiKhoanMoiCungSdtLienHeDuocVaThanhVienKhongConUniqueTheoSdt() throws Exception {
        String sdt = "0966" + (1000 + (int) (Math.random() * 8999)) + "0";
        long t1 = jdbc.queryForObject("INSERT INTO TAI_KHOAN(ho_ten, so_dien_thoai, email, mat_khau_hash, trang_thai) VALUES ('H9a', ?, ?, 'x', 'HOAT_DONG') RETURNING id",
                Long.class, sdt, "h9a-" + UUID.randomUUID() + "@x.vn");
        long t2 = jdbc.queryForObject("INSERT INTO TAI_KHOAN(ho_ten, so_dien_thoai, email, mat_khau_hash, trang_thai) VALUES ('H9b', ?, ?, 'x', 'HOAT_DONG') RETURNING id",
                Long.class, sdt, "h9b-" + UUID.randomUUID() + "@x.vn");
        B b = toChucB();
        long m1 = TaiKhoanThu.them(jdbc, t1, "THO", 1L, null);
        long m2 = TaiKhoanThu.them(jdbc, t2, "THO", b.toChucId(), null);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM NGUOI_DUNG WHERE id IN (?, ?) AND so_dien_thoai = ?", Integer.class, m1, m2, sdt)).isEqualTo(2);
    }

    @Test
    void h11_qthtChiThayNhatKyNenTang() throws Exception {
        jdbc.update("INSERT INTO NHAT_KY_THAO_TAC(nguoi_dung_id, hanh_dong, doi_tuong, gia_tri_sau) VALUES (3, 'H11', 'PHONG:1', 'GIA_TRI_NGHIEP_VU')");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM NHAT_KY_THAO_TAC WHERE to_chuc_id IS NOT NULL", Integer.class)).isPositive();
        long nenTang = jdbc.queryForObject("SELECT COUNT(*) FROM NHAT_KY_THAO_TAC WHERE to_chuc_id IS NULL", Long.class);
        mockMvc.perform(get("/api/nhat-ky-thao-tac?size=200").header("Authorization", "Bearer " + dangNhapMau(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(nenTang))
                .andExpect(jsonPath("$.items[?(@.giaTriSau=='GIA_TRI_NGHIEP_VU')]").isEmpty());
    }

    @Test
    void h12_qthtKhongThayToaNhaCuaToChucNao() throws Exception {
        mockMvc.perform(get("/api/toa-nha").header("Authorization", "Bearer " + dangNhapMau(1L)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void h18_khongSuaDuocCuTruCuaHoSoNguoiThueToChucKhac() throws Exception {
        B b = toChucB();
        long hoSoA = themNguoiThue(1L, "H18" + UUID.randomUUID().toString().substring(0, 8));
        themHopDong(themPhong(1L), hoSoA);
        String body = "{\"trangThaiLuuTru\":\"DA_THONG_BAO_LUU_TRU\",\"ngayKhaiBao\":\"2020-01-01\"}";
        mockMvc.perform(put("/api/toa-nha/" + b.toaId() + "/cu-tru/" + hoSoA).header("Authorization", "Bearer " + b.quanLyToken())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        mockMvc.perform(put("/api/toa-nha/1/cu-tru/" + hoSoA).header("Authorization", "Bearer " + b.quanLyToken())
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT trang_thai_luu_tru FROM NGUOI_THUE WHERE id = ?", String.class, hoSoA)).isEqualTo("CHUA_KHAI_BAO");
    }

    // ---- nền DB + token (spec §1.4, §2) ----

    @Test
    void db_phanQuyenToaCheoToChucBiTuChoi() throws Exception {
        B b = toChucB();
        assertThatThrownBy(() -> jdbc.update("INSERT INTO PHAN_QUYEN_TOA(nguoi_dung_id, toa_nha_id) VALUES (3, ?)", b.toaId()))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void db_hopDongVoiNguoiThueKhacToChucBiTuChoi() throws Exception {
        B b = toChucB();
        long hoSoA = themNguoiThue(1L, "DB" + UUID.randomUUID().toString().substring(0, 8));
        assertThatThrownBy(() -> themHopDong(b.phongId(), hoSoA)).isInstanceOf(DataAccessException.class);
    }

    @Test
    void db_khongDoiDuocToChucHoacTaiKhoanCuaThanhVien_vaMotTaiKhoanMotThanhVienMoiToChuc() throws Exception {
        B b = toChucB();
        assertThatThrownBy(() -> jdbc.update("UPDATE NGUOI_DUNG SET to_chuc_id = ? WHERE id = 3", b.toChucId()))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE NGUOI_DUNG SET tai_khoan_id = 2 WHERE id = 3"))
                .isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO NGUOI_DUNG(tai_khoan_id, to_chuc_id, ho_ten, so_dien_thoai, vai_tro, trang_thai) "
                        + "VALUES (3, 1, 'Trung', '0900000003', 'THO', 'HOAT_DONG')"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void db_nhatKyVanBatBienSauV65() {
        Integer bat = jdbc.queryForObject(
                "SELECT COUNT(*) FROM pg_trigger WHERE tgrelid = 'nhat_ky_thao_tac'::regclass AND tgname = 'trg_nhat_ky_bat_bien' AND tgenabled = 'O'",
                Integer.class);
        assertThat(bat).isEqualTo(1);
    }

    @Test
    void token_claimThanhVienCuaTaiKhoanKhacBi401_vaToChucBiKhoaBi403() throws Exception {
        NguoiDungDangNhap nd3 = thanhVien.findThanhVienChoXacThuc(3L).orElseThrow();
        NguoiDungDangNhap gia = new NguoiDungDangNhap(nd3.id(), nd3.hoTen(), nd3.soDienThoai(), nd3.matKhauHash(), nd3.vaiTro(),
                nd3.trangThai(), nd3.phienBanToken(), nd3.nguoiThueId(), 0, null, null, 2L, nd3.toChucId(),
                nd3.phienBanTaiKhoan(), nd3.email(), false);
        mockMvc.perform(get("/api/toa-nha").header("Authorization", "Bearer " + tokens.createToken(gia)))
                .andExpect(status().isUnauthorized());

        String token = tokens.createToken(nd3);
        mockMvc.perform(get("/api/toa-nha").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
        jdbc.update("UPDATE TO_CHUC SET trang_thai = 'BI_KHOA' WHERE id = 1");
        try {
            mockMvc.perform(get("/api/toa-nha").header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.ma").value("TO_CHUC_BI_KHOA"));
        } finally {
            jdbc.update("UPDATE TO_CHUC SET trang_thai = 'HOAT_DONG' WHERE id = 1");
        }
    }

    @Test
    void dangNhapSdtNamTaiKhoanMauRaTokenDungVai() throws Exception {
        String[] vai = {null, "QTHT", "CHU", "QUAN_LY", "THO", "NGUOI_THUE"};
        for (int id = 1; id <= 5; id++) {
            String[] claims = dangNhapMau(id).split("\\.");
            String payload = new String(java.util.Base64.getUrlDecoder().decode(claims[1]));
            assertThat(payload).contains("\"vai\":\"" + vai[id] + "\"").contains("\"tk\":" + id);
        }
    }

    // ---- fixture ----

    record B(long toChucId, long toaId, long phongId, String quanLyToken) {
    }

    private B toChucB() throws Exception {
        String ma = "b-" + UUID.randomUUID().toString().substring(0, 8);
        long toChuc = jdbc.queryForObject("INSERT INTO TO_CHUC(ma, ten, trang_thai) VALUES (?, 'To chuc B', 'HOAT_DONG') RETURNING id", Long.class, ma);
        long toa = jdbc.queryForObject(
                "INSERT INTO TOA_NHA(to_chuc_id, ma_toa, ten, dia_chi, so_tang, ngay_chot_so, so_ngay_han_tt, tk_ngan_hang, nguong_that_thoat, ma_ngan_hang) "
                        + "VALUES (?, 'TB', 'Toa B', 'HN', 3, 25, 7, '9704000000000001', 100000, '970422') RETURNING id", Long.class, toChuc);
        long phong = jdbc.queryForObject(
                "INSERT INTO PHONG(toa_nha_id, so_phong, tang, dien_tich, suc_chua, gia_thue_mac_dinh, loai_phong, trang_thai) "
                        + "VALUES (?, 'B101', 1, 20, 4, 3000000, 'Studio', 'TRONG') RETURNING id", Long.class, toa);
        String matKhau = "pw-" + UUID.randomUUID();
        long quanLy = TaiKhoanThu.tao(jdbc, "QUAN_LY", toChuc, hasher.hash(matKhau), null);
        jdbc.update("INSERT INTO PHAN_QUYEN_TOA(nguoi_dung_id, toa_nha_id) VALUES (?, ?)", quanLy, toa);
        String sdt = TaiKhoanThu.soDienThoai(jdbc, TaiKhoanThu.taiKhoanCua(jdbc, quanLy));
        return new B(toChuc, toa, phong, dangNhapBang(sdt, matKhau));
    }

    private long themPhong(long toaId) {
        return jdbc.queryForObject(
                "INSERT INTO PHONG(toa_nha_id, so_phong, tang, dien_tich, suc_chua, gia_thue_mac_dinh, loai_phong, trang_thai) "
                        + "VALUES (?, ?, 1, 20, 4, 3000000, 'Studio', 'TRONG') RETURNING id",
                Long.class, toaId, "H" + UUID.randomUUID().toString().substring(0, 8));
    }

    private long themYeuCau(long phongId) {
        return jdbc.queryForObject(
                "INSERT INTO YEU_CAU_SUA_CHUA(phong_id, nguoi_tao_id, hang_muc, mo_ta, muc_do, trang_thai) "
                        + "VALUES (?, 3, 'Dien', 'Kiem tra', 'THUONG', 'MOI_TIEP_NHAN') RETURNING id", Long.class, phongId);
    }

    private long themNguoiThue(long toChucId, String soGiayTo) {
        return jdbc.queryForObject(
                "INSERT INTO NGUOI_THUE(to_chuc_id, ho_ten, ngay_sinh, so_dien_thoai, so_giay_to, que_quan) "
                        + "VALUES (?, 'Ho so mau', DATE '1999-01-01', '0908000000', ?, 'Thanh Hoa') RETURNING id",
                Long.class, toChucId, soGiayTo);
    }

    private long themHopDong(long phongId, long nguoiThueId) {
        return jdbc.queryForObject(
                "INSERT INTO HOP_DONG(phong_id, nguoi_thue_id, ngay_bat_dau, ngay_ket_thuc, gia_thue, tien_coc, so_ngay_bao_truoc, trang_thai) "
                        + "VALUES (?, ?, DATE '2040-01-01', DATE '2041-01-01', 3000000, 3000000, 30, 'HIEU_LUC') RETURNING id",
                Long.class, phongId, nguoiThueId);
    }

    private String hopDongJson(long phongId, long nguoiThueId) {
        return """
                {"phongId":%d,"nguoiThueId":%d,"ngayBatDau":"2040-09-01","ngayKetThuc":"2041-08-31",
                 "giaThue":"3500000.00","tienCoc":"3500000.00","soNgayBaoTruoc":30,"dichVuApDung":[]}
                """.formatted(phongId, nguoiThueId);
    }

    private static final String[] SDT_MAU = {null, "0900000001", "0900000002", "0900000003", "0900000004", "0900000006"};

    /** Đăng nhập một trong 5 tài khoản mẫu V2 (id 1..5) bằng mật khẩu tạm. */
    private String dangNhapMau(long nguoiDungId) throws Exception {
        String matKhau = "pw-" + UUID.randomUUID();
        jdbc.update("UPDATE " + bangMatKhau() + " SET mat_khau_hash = ? WHERE id = ?", hasher.hash(matKhau), nguoiDungId);
        return dangNhapBang(SDT_MAU[(int) nguoiDungId], matKhau);
    }

    /** Sau V65 mật khẩu nằm ở TAI_KHOAN (cùng id với thành viên cũ). */
    private String bangMatKhau() {
        Integer coBang = jdbc.queryForObject("SELECT COUNT(*) FROM information_schema.tables WHERE table_name = 'tai_khoan'", Integer.class);
        return coBang != null && coBang > 0 ? "TAI_KHOAN" : "NGUOI_DUNG";
    }

    private String dangNhapBang(String sdt, String matKhau) throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"soDienThoai\":\"%s\",\"matKhau\":\"%s\"}".formatted(sdt, matKhau)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int start = body.indexOf("\"token\":\"") + 9;
        return body.substring(start, body.indexOf('"', start));
    }
}
