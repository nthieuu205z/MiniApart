package com.prj1.ccm.thamgia;

import com.prj1.ccm.auth.JwtTokenService;
import com.prj1.ccm.auth.NguoiDungRepository;
import com.prj1.ccm.support.HaiToChucFixture;
import com.prj1.ccm.support.TaiKhoanThu;
import com.prj1.ccm.support.TestPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** S3: mã tham gia (spec §4.1) - tạo, nhập, 404 chung, đua nhau, quyền, đoán mã. */
@Testcontainers
@SpringBootTest(properties = "app.nhac-tien.enabled=false")
@AutoConfigureMockMvc
class MaThamGiaIntegrationTest {
    @Container
    static final TestPostgres POSTGRES = new TestPostgres("postgres:17-alpine");

    @DynamicPropertySource
    static void ds(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @Autowired JwtTokenService tokens;
    @Autowired NguoiDungRepository thanhVienRepo;

    private HaiToChucFixture f;

    private HaiToChucFixture fx() {
        return f == null ? f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo) : f;
    }

    private MockHttpServletResponse goi(String method, String url, Object body, String token) throws Exception {
        var rb = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request(org.springframework.http.HttpMethod.valueOf(method), url);
        if (token != null) rb = rb.header("Authorization", "Bearer " + token);
        if (body != null) rb = rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb).andReturn().getResponse();
    }

    /** Tài khoản có email, chưa thuộc tổ chức nào; trả {id, token tài khoản}. */
    private Object[] khach() {
        long id = TaiKhoanThu.taoTaiKhoanEmail(jdbc, "Khach " + UUID.randomUUID(), "k" + UUID.randomUUID().toString().substring(0, 8) + "@example.com", "x");
        return new Object[]{id, tokens.createTokenTaiKhoan(id, 0)};
    }

    private String tk(Object[] k) {
        return (String) k[1];
    }

    private JsonNode taoMa(String token, Map<String, Object> body, int status) throws Exception {
        MockHttpServletResponse r = goi("POST", "/api/ma-tham-gia", body, token);
        assertThat(r.getStatus()).as(r.getContentAsString()).isEqualTo(status);
        return json.readTree(r.getContentAsString());
    }

    private String chu(HaiToChucFixture.ToChuc t) {
        return fx().token(t.thanhVien().get("CHU"));
    }

    private static String sha(String s) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(s.getBytes(StandardCharsets.UTF_8)));
    }

    private int thamGia(Object[] k, String ma) throws Exception {
        return goi("POST", "/api/tham-gia", Map.of("ma", ma), tk(k)).getStatus();
    }

    @Test
    void taoMa_chiTraMaGocMotLan_dbChiCoSha256() throws Exception {
        JsonNode r = taoMa(chu(fx().a), Map.of("vaiTro", "THO"), 201);
        String ma = r.path("ma").asString();
        assertThat(ma).matches("[0-9A-HJKMNP-TV-Z]{5}-[0-9A-HJKMNP-TV-Z]{5}");
        assertThat(r.path("lienKet").asString()).endsWith("/tham-gia#ma=" + ma);
        String hash = jdbc.queryForObject("SELECT ma_hash FROM MA_THAM_GIA WHERE id = ?", String.class, r.path("id").asLong());
        assertThat(hash).isEqualTo(sha(ma.replace("-", "")));
        assertThat(jdbc.queryForObject("SELECT ma_cuoi FROM MA_THAM_GIA WHERE id = ?", String.class, r.path("id").asLong())).isEqualTo(ma.substring(7));
        String ds = goi("GET", "/api/ma-tham-gia", null, chu(fx().a)).getContentAsString();
        assertThat(ds).contains("\"maCuoi\":\"" + ma.substring(7) + "\"").doesNotContain(ma).doesNotContain(ma.replace("-", ""));
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NHAT_KY_THAO_TAC WHERE hanh_dong = 'TAO_MA_THAM_GIA' AND doi_tuong = ?", Integer.class,
                "MA_THAM_GIA:" + r.path("id").asLong())).isEqualTo(1);
    }

    @Test
    void nhapMaTho_taoThanhVienDungVai_chonSanToChuc_vaChuanHoaMa() throws Exception {
        String ma = taoMa(chu(fx().a), Map.of("vaiTro", "THO"), 201).path("ma").asString();
        Object[] k = khach();
        // gõ thường, có khoảng trắng, O→0, I/L→1 đều được
        String go = ma.toLowerCase().replace("-", " ").replace('0', 'o').replace('1', 'l');
        JsonNode xem = json.readTree(goi("POST", "/api/tham-gia/xem", Map.of("ma", go), tk(k)).getContentAsString());
        assertThat(xem.path("vaiTro").asString()).isEqualTo("THO");
        assertThat(xem.path("tenToChuc").asString()).contains("ORG_A_MARKER");
        MockHttpServletResponse r = goi("POST", "/api/tham-gia", Map.of("ma", go), tk(k));
        assertThat(r.getStatus()).isEqualTo(200);
        JsonNode kq = json.readTree(r.getContentAsString());
        assertThat(kq.path("trangThai").asString()).isEqualTo("HOAT_DONG");
        assertThat(kq.path("dangChon").path("toChuc").path("id").asLong()).isEqualTo(fx().a.id());
        String dsToChuc = goi("GET", "/api/tai-khoan/to-chuc", null, kq.path("token").asString()).getContentAsString();
        assertThat(dsToChuc).contains("ORG_A_MARKER").contains("THO");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NGUOI_DUNG WHERE tai_khoan_id = ? AND to_chuc_id = ? AND vai_tro = 'THO' AND trang_thai = 'HOAT_DONG'",
                Integer.class, k[0], fx().a.id())).isEqualTo(1);
    }

    @Test
    void maQuanLy_choDuyet_vaoDuocSauKhiChuDuyet_vaChiThayToaCuaMa() throws Exception {
        String ma = taoMa(chu(fx().a), Map.of("vaiTro", "QUAN_LY", "toaNhaId", fx().a.toaNhaId()), 201).path("ma").asString();
        Object[] k = khach();
        JsonNode kq = json.readTree(goi("POST", "/api/tham-gia", Map.of("ma", ma), tk(k)).getContentAsString());
        assertThat(kq.path("trangThai").asString()).isEqualTo("CHO_DUYET");
        assertThat(kq.path("token").isNull() || kq.path("token").isMissingNode()).isTrue();
        long tv = jdbc.queryForObject("SELECT id FROM NGUOI_DUNG WHERE tai_khoan_id = ?", Long.class, k[0]);
        assertThat(goi("POST", "/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", tv), tk(k)).getStatus()).isEqualTo(404);
        assertThat(goi("GET", "/api/tai-khoan/to-chuc", null, tk(k)).getContentAsString()).contains("CHO_DUYET");

        assertThat(goi("POST", "/api/thanh-vien/" + tv + "/duyet", null, chu(fx().a)).getStatus()).isEqualTo(204);
        String token = json.readTree(goi("POST", "/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", tv), tk(k)).getContentAsString()).path("token").asString();
        String toaNha = goi("GET", "/api/toa-nha", null, token).getContentAsString();
        assertThat(toaNha).contains("ORG_A_MARKER").doesNotContain("ORG_B_MARKER");
        assertThat(jdbc.queryForList("SELECT toa_nha_id FROM PHAN_QUYEN_TOA WHERE nguoi_dung_id = ?", Long.class, tv)).containsExactly(fx().a.toaNhaId());
    }

    @Test
    void maNguoiThue_xemTruocCheTen_hoSoDaCoNguoiNhan409_hoSoTrongNhanDuoc() throws Exception {
        var a = fx().a;
        String ma = taoMa(chu(a), Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", a.nguoiThueId()), 201).path("ma").asString();
        Object[] k = khach();
        JsonNode xem = json.readTree(goi("POST", "/api/tham-gia/xem", Map.of("ma", ma), tk(k)).getContentAsString());
        assertThat(xem.path("tenToa").asString()).contains("ORG_A_MARKER");
        assertThat(xem.path("phong").asString()).isEqualTo("A101");
        assertThat(xem.path("hoTenChe").asString()).doesNotContain("ORG_A_MARKER").contains("O***");
        assertThat(thamGia(k, ma)).isEqualTo(409); // hồ sơ của fixture đã có thành viên NT

        long hoSo = jdbc.queryForObject("INSERT INTO NGUOI_THUE(to_chuc_id, ho_ten, ngay_sinh, so_dien_thoai, so_giay_to, que_quan) "
                + "VALUES (?, 'Hồ sơ trống', DATE '2000-01-01', '0908111222', ?, 'HN') RETURNING id", Long.class, a.id(), "GT" + UUID.randomUUID().toString().substring(0, 10));
        String ma2 = taoMa(chu(a), Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", hoSo), 201).path("ma").asString();
        assertThat(thamGia(k, ma2)).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT nguoi_thue_id FROM NGUOI_DUNG WHERE tai_khoan_id = ? AND to_chuc_id = ?", Long.class, k[0], a.id())).isEqualTo(hoSo);
        assertThat(thamGia(khach(), ma2)).isEqualTo(404); // dùng một lần, đã hết
    }

    @Test
    void moiLyDoKhongDungDuoc_traCungMot404CungThan() throws Exception {
        var a = fx().a;
        String hetHan = taoMa(chu(a), Map.of("vaiTro", "THO"), 201).path("ma").asString();
        jdbc.update("UPDATE MA_THAM_GIA SET het_han = now() - interval '1 minute' WHERE ma_hash = ?", sha(hetHan.replace("-", "")));
        JsonNode thuHoi = taoMa(chu(a), Map.of("vaiTro", "THO"), 201);
        assertThat(goi("POST", "/api/ma-tham-gia/" + thuHoi.path("id").asLong() + "/thu-hoi", null, chu(a)).getStatus()).isEqualTo(204);
        String dungHet = taoMa(chu(a), Map.of("vaiTro", "THO", "soLanToiDa", 1), 201).path("ma").asString();
        assertThat(thamGia(khach(), dungHet)).isEqualTo(200);
        String khoaToChuc = taoMa(chu(fx().b), Map.of("vaiTro", "THO"), 201).path("ma").asString();
        jdbc.update("UPDATE TO_CHUC SET trang_thai = 'BI_KHOA' WHERE id = ?", fx().b.id());
        try {
            List<String> thanTraVe = new java.util.ArrayList<>();
            for (String ma : List.of(hetHan, thuHoi.path("ma").asString(), dungHet, khoaToChuc, "ABCDE-FGHJK", "toolong-code-xyz", "")) {
                MockHttpServletResponse r = goi("POST", "/api/tham-gia", Map.of("ma", ma), tk(khach()));
                assertThat(r.getStatus()).as(ma).isEqualTo(404);
                thanTraVe.add(r.getContentAsString());
                assertThat(goi("POST", "/api/tham-gia/xem", Map.of("ma", ma), tk(khach())).getContentAsString()).isEqualTo(thanTraVe.get(0));
            }
            assertThat(thanTraVe).as("cùng một thân cho mọi lý do").containsOnly(thanTraVe.get(0));
        } finally {
            jdbc.update("UPDATE TO_CHUC SET trang_thai = 'HOAT_DONG' WHERE id = ?", fx().b.id());
        }
    }

    @Test
    void maNhieuLan_dungDungSoLanToiDa_lanKeTiep404() throws Exception {
        String ma = taoMa(chu(fx().a), Map.of("vaiTro", "THO", "soLanToiDa", 3), 201).path("ma").asString();
        for (int i = 0; i < 3; i++) assertThat(thamGia(khach(), ma)).isEqualTo(200);
        assertThat(thamGia(khach(), ma)).isEqualTo(404);
        assertThat(jdbc.queryForObject("SELECT so_lan_da_dung FROM MA_THAM_GIA WHERE ma_hash = ?", Integer.class, sha(ma.replace("-", "")))).isEqualTo(3);
    }

    @Test
    void haiRequestNhapCungMaMotLanChayDongThoi_dungMotThanhVien() throws Exception {
        String ma = taoMa(chu(fx().a), Map.of("vaiTro", "THO"), 201).path("ma").asString();
        Object[] k1 = khach(), k2 = khach();
        ExecutorService ex = Executors.newFixedThreadPool(2);
        CountDownLatch xuatPhat = new CountDownLatch(1);
        List<Future<Integer>> kq = List.of(ex.submit(() -> {
            xuatPhat.await();
            return thamGia(k1, ma);
        }), ex.submit(() -> {
            xuatPhat.await();
            return thamGia(k2, ma);
        }));
        xuatPhat.countDown();
        List<Integer> trangThai = List.of(kq.get(0).get(), kq.get(1).get());
        ex.shutdown();
        assertThat(trangThai).containsExactlyInAnyOrder(200, 404);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NGUOI_DUNG WHERE ma_tham_gia_id = (SELECT id FROM MA_THAM_GIA WHERE ma_hash = ?)", Integer.class,
                sha(ma.replace("-", "")))).isEqualTo(1);
    }

    @Test
    void daLaThanhVien409_vaEmailRangBuocKhacEmailTaiKhoan404() throws Exception {
        String ma = taoMa(chu(fx().a), Map.of("vaiTro", "THO", "soLanToiDa", 5), 201).path("ma").asString();
        Object[] k = khach();
        assertThat(thamGia(k, ma)).isEqualTo(200);
        assertThat(thamGia(k, ma)).isEqualTo(409);

        long maRb = jdbc.queryForObject("INSERT INTO MA_THAM_GIA(to_chuc_id, ma_hash, ma_cuoi, vai_tro, email_rang_buoc, can_duyet, so_lan_toi_da, het_han, tao_boi_id) "
                + "VALUES (?, ?, 'ZZZZ', 'THO', 'dung@example.com', FALSE, 1, now() + interval '1 day', ?) RETURNING id", Long.class,
                fx().a.id(), sha("ABCDEFGHJK"), fx().a.thanhVien().get("CHU"));
        assertThat(maRb).isPositive();
        assertThat(thamGia(khach(), "ABCDE-FGHJK")).isEqualTo(404);
        long dung = TaiKhoanThu.taoTaiKhoanEmail(jdbc, "Dung", "dung@example.com", "x");
        assertThat(goi("POST", "/api/tham-gia", Map.of("ma", "ABCDE-FGHJK"), tokens.createTokenTaiKhoan(dung, 0)).getStatus()).isEqualTo(200);
    }

    @Test
    void quyenTaoMa_QLchiTaoNguoiThueTrongToaDuocGiao_vaChuKhongVuotToChuc() throws Exception {
        var a = fx().a;
        String ql = fx().token(a.thanhVien().get("QL"));
        taoMa(ql, Map.of("vaiTro", "QUAN_LY", "toaNhaId", a.toaNhaId()), 403);
        taoMa(ql, Map.of("vaiTro", "THO"), 403);
        taoMa(ql, Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", a.nguoiThueId()), 201);
        // hồ sơ + hợp đồng ở toà thứ hai của A mà QL không được giao -> 404
        long toa2 = jdbc.queryForObject("INSERT INTO TOA_NHA(to_chuc_id, ma_toa, ten, dia_chi, so_tang, ngay_chot_so, so_ngay_han_tt, tk_ngan_hang, nguong_that_thoat, ma_ngan_hang) "
                + "VALUES (?, 'TA2', 'Toa hai', 'HN', 3, 25, 7, '9704000000000001', 100000, '970422') RETURNING id", Long.class, a.id());
        long phong2 = jdbc.queryForObject("INSERT INTO PHONG(toa_nha_id, so_phong, tang, dien_tich, suc_chua, gia_thue_mac_dinh, loai_phong, trang_thai) "
                + "VALUES (?, 'X1', 1, 20, 4, 3000000, 'Studio', 'TRONG') RETURNING id", Long.class, toa2);
        long hoSo = jdbc.queryForObject("INSERT INTO NGUOI_THUE(to_chuc_id, ho_ten, ngay_sinh, so_dien_thoai, so_giay_to, que_quan) "
                + "VALUES (?, 'Ngoai toa', DATE '2000-01-01', '0908111333', ?, 'HN') RETURNING id", Long.class, a.id(), "GT" + UUID.randomUUID().toString().substring(0, 10));
        jdbc.update("INSERT INTO HOP_DONG(phong_id, nguoi_thue_id, ngay_bat_dau, ngay_ket_thuc, gia_thue, tien_coc, so_ngay_bao_truoc, trang_thai) "
                + "VALUES (?, ?, DATE '2040-01-01', DATE '2041-01-01', 3000000, 3000000, 30, 'HIEU_LUC')", phong2, hoSo);
        taoMa(ql, Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", hoSo), 404);
        taoMa(chu(a), Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", hoSo), 201);
        // CHU A với toà / hồ sơ của B -> 404
        taoMa(chu(a), Map.of("vaiTro", "QUAN_LY", "toaNhaId", fx().b.toaNhaId()), 404);
        taoMa(chu(a), Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", fx().b.nguoiThueId()), 404);
        // vai trò/trường không khớp, số lần/hạn ngoài khoảng -> 400
        taoMa(chu(a), Map.of("vaiTro", "QUAN_LY"), 400);
        taoMa(chu(a), Map.of("vaiTro", "THO", "toaNhaId", a.toaNhaId()), 400);
        taoMa(chu(a), Map.of("vaiTro", "THO", "soLanToiDa", 51), 400);
        taoMa(chu(a), Map.of("vaiTro", "THO", "hanNgay", 31), 400);
        taoMa(chu(a), Map.of("vaiTro", "CHU"), 400);
        // THO / NGUOI_THUE không tạo được mã
        taoMa(fx().token(a.thanhVien().get("THO")), Map.of("vaiTro", "THO"), 403);
    }

    @Test
    void danhSachVaThuHoi_QLchiThayMaMinhTao() throws Exception {
        var a = fx().a;
        String ql = fx().token(a.thanhVien().get("QL"));
        long cua = taoMa(ql, Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", a.nguoiThueId()), 201).path("id").asLong();
        long cuaChu = taoMa(chu(a), Map.of("vaiTro", "THO"), 201).path("id").asLong();
        String dsQl = goi("GET", "/api/ma-tham-gia", null, ql).getContentAsString();
        assertThat(dsQl).contains("\"id\":" + cua + ",").doesNotContain("\"id\":" + cuaChu + ",");
        assertThat(goi("GET", "/api/ma-tham-gia", null, chu(a)).getContentAsString()).contains("\"id\":" + cua + ",").contains("\"id\":" + cuaChu + ",");
        assertThat(goi("POST", "/api/ma-tham-gia/" + cuaChu + "/thu-hoi", null, ql).getStatus()).isEqualTo(404);
        assertThat(goi("POST", "/api/ma-tham-gia/" + cua + "/thu-hoi", null, chu(fx().b)).getStatus()).isEqualTo(404);
        assertThat(goi("POST", "/api/ma-tham-gia/" + cua + "/thu-hoi", null, ql).getStatus()).isEqualTo(204);
        assertThat(goi("GET", "/api/ma-tham-gia", null, chu(a)).getContentAsString()).contains("DA_THU_HOI");
    }

    @Test
    void doanMa_lanSaiThu11TrongGioCuaMotTaiKhoan429_taiKhoanKhacVanDuocThu() throws Exception {
        Object[] k = khach();
        for (int i = 0; i < 10; i++) assertThat(thamGia(k, "ABCDE-FGHJ" + "KMNPQRSTVWXYZ".charAt(i))).isEqualTo(404);
        assertThat(thamGia(k, "ABCDE-FGHJK")).isEqualTo(429);
        assertThat(goi("POST", "/api/tham-gia/xem", Map.of("ma", "ABCDE-FGHJK"), tk(k)).getStatus()).isEqualTo(429);
        assertThat(thamGia(khach(), "ABCDE-FGHJK")).isEqualTo(404);
    }

    /** H9 còn lại: nhập mã không báo 409 theo SĐT toàn hệ thống; endpoint "kích hoạt tài khoản" của người ở cùng đã gỡ. */
    @Test
    void h9_nhapMaKhongBaoTrungSdtToanHeThong_vaEndpointKichHoatTaiKhoanDaGo() throws Exception {
        var a = fx().a;
        String sdt = "0911" + String.format("%06d", Math.abs(UUID.randomUUID().getMostSignificantBits()) % 1_000_000);
        TaiKhoanThu.taoTaiKhoan(jdbc, "Da dung sdt nay", sdt, "x"); // tài khoản cũ khác đã giữ SĐT này
        long hoSo = jdbc.queryForObject("INSERT INTO NGUOI_THUE(to_chuc_id, ho_ten, ngay_sinh, so_dien_thoai, so_giay_to, que_quan) "
                + "VALUES (?, 'Cung sdt', DATE '2000-01-01', ?, ?, 'HN') RETURNING id", Long.class, a.id(), sdt, "GT" + UUID.randomUUID().toString().substring(0, 10));
        long khach = jdbc.queryForObject("INSERT INTO TAI_KHOAN(ho_ten, email, email_xac_thuc_luc, so_dien_thoai, mat_khau_hash, trang_thai) "
                + "VALUES ('Khach', ?, now(), ?, 'x', 'HOAT_DONG') RETURNING id", Long.class, "h9-" + UUID.randomUUID() + "@example.com", sdt);
        String ma = taoMa(chu(a), Map.of("vaiTro", "NGUOI_THUE", "nguoiThueId", hoSo), 201).path("ma").asString();
        assertThat(goi("POST", "/api/tham-gia", Map.of("ma", ma), tokens.createTokenTaiKhoan(khach, 0)).getStatus()).isEqualTo(200);
        assertThat(goi("POST", "/api/hop-dong/" + a.hopDongId() + "/nguoi-o-cung/" + hoSo + "/kich-hoat-tai-khoan", null, chu(a)).getStatus()).isIn(404, 405);
    }

    @Test
    void chuanHoaMa() {
        assertThat(MaThamGiaService.chuanHoa(" abcde-fghjk ")).isEqualTo("ABCDEFGHJK");
        assertThat(MaThamGiaService.chuanHoa("0123O IL456")).isEqualTo("0123011456");
        assertThat(MaThamGiaService.chuanHoa("ABCDE-FGHJU")).isEmpty(); // U không thuộc bảng Crockford
        assertThat(MaThamGiaService.chuanHoa("ABC")).isEmpty();
        assertThat(MaThamGiaService.chuanHoa(null)).isEmpty();
        var m = MaThamGiaService.sinhMa();
        assertThat(MaThamGiaService.chuanHoa(m.ma())).isEqualTo(m.ma().replace("-", "")).hasSize(10);
    }
}
