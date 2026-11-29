package com.prj1.ccm.auth;

import com.prj1.ccm.email.EmailGiaoDich;
import com.prj1.ccm.email.HopThuDev;
import com.prj1.ccm.email.ThuGiaoDich;
import com.prj1.ccm.support.TaiKhoanThu;
import com.prj1.ccm.support.TestPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** S2: đăng ký → xác thực email → đặt mật khẩu, quên/đặt lại mật khẩu, đăng nhập email/SĐT, chuyển/tạo tổ chức. */
@Testcontainers
@SpringBootTest(properties = "app.nhac-tien.enabled=false")
@AutoConfigureMockMvc
class TaiKhoanEmailIntegrationTest {
    @Container
    static final TestPostgres POSTGRES = new TestPostgres("postgres:17-alpine");
    private static final Pattern MA = Pattern.compile("#ma=([A-Za-z0-9_-]+)");

    @DynamicPropertySource
    static void ds(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;
    @Autowired EmailGiaoDich email;
    @Autowired PasswordHasher hasher;
    @Autowired TaiKhoanService taiKhoanService;

    private HopThuDev hop() {
        return (HopThuDev) email;
    }

    private String emailMoi() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private String matKhauMoi() {
        return "mk-" + UUID.randomUUID();
    }

    private ResultActions postJson(String url, Object body, String token) throws Exception {
        var rb = post(url).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (token != null) rb = rb.header("Authorization", "Bearer " + token);
        return mvc.perform(rb);
    }

    private long soThu(String den) {
        return hop().thuGanNhat().stream().filter(t -> t.den().equalsIgnoreCase(den)).count();
    }

    /** Thư gửi bất đồng bộ: chờ tới khi địa chỉ này có đủ n thư (tối đa 5 giây). */
    private ThuGiaoDich choThu(String den, long n) throws Exception {
        for (int i = 0; i < 100 && soThu(den) < n; i++) Thread.sleep(50);
        assertThat(soThu(den)).as("thư tới " + den).isGreaterThanOrEqualTo(n);
        return hop().thuCuoiCho(den);
    }

    private String maTrongThu(ThuGiaoDich thu) {
        Matcher m = MA.matcher(thu.text());
        assertThat(m.find()).as("thư có link #ma=").isTrue();
        return m.group(1);
    }

    private JsonNode claims(String token) throws Exception {
        return json.readTree(Base64.getUrlDecoder().decode(token.split("\\.")[1]));
    }

    private String dangKyVaKichHoat(String mail, String matKhau) throws Exception {
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null).andExpect(status().isAccepted());
        String ma = maTrongThu(choThu(mail, 1));
        String body = postJson("/api/auth/xac-thuc-email", Map.of("ma", ma, "matKhau", matKhau), null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return json.readTree(body).path("token").asString();
    }

    private long taiKhoanEmail(String mail, String matKhau) {
        return jdbc.queryForObject("INSERT INTO TAI_KHOAN(ho_ten, email, so_dien_thoai, mat_khau_hash, trang_thai) "
                + "VALUES ('Nguoi Email', ?, '0911222333', ?, 'HOAT_DONG') RETURNING id", Long.class, mail, hasher.hash(matKhau));
    }

    private long toChuc(String ten, String trangThai) {
        return jdbc.queryForObject("INSERT INTO TO_CHUC(ma, ten, trang_thai) VALUES (?, ?, ?) RETURNING id", Long.class,
                "t-" + UUID.randomUUID().toString().substring(0, 8), ten, trangThai);
    }

    private String dangNhap(String dinhDanh, String matKhau) throws Exception {
        return postJson("/api/auth/login", Map.of("dinhDanh", dinhDanh, "matKhau", matKhau), null)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    // ---- đăng ký + xác thực ----

    @Test
    void dangKy_thuCoLink_xemMaCheEmail_xacThucDatMatKhau_tokenKhongCoNd() throws Exception {
        String mail = emailMoi();
        String mk = matKhauMoi();
        String thanVan = postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null)
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        assertThat(thanVan).contains("thongBao");
        ThuGiaoDich thu = choThu(mail, 1);
        assertThat(thu.tieuDe()).isEqualTo("Xác nhận email để bắt đầu dùng Lumor");
        assertThat(thu.text()).contains("http://127.0.0.1:5173/xac-thuc-email#ma=");
        String ma = maTrongThu(thu);
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM TAI_KHOAN WHERE lower(email) = ?", String.class, mail)).isEqualTo("CHO_XAC_THUC");

        postJson("/api/auth/xac-thuc-email/xem", Map.of("ma", ma), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.emailChe").value(mail.charAt(0) + "***" + mail.substring(mail.indexOf('@'))));

        String body = postJson("/api/auth/xac-thuc-email", Map.of("ma", ma, "matKhau", mk), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.dangChon").value(nullValue()))
                .andReturn().getResponse().getContentAsString();
        JsonNode c = claims(json.readTree(body).path("token").asString());
        assertThat(c.has("nd")).isFalse();
        assertThat(c.has("tk")).isTrue();
        assertThat(jdbc.queryForMap("SELECT trang_thai, email_xac_thuc_luc IS NOT NULL AS da FROM TAI_KHOAN WHERE lower(email) = ?", mail))
                .containsEntry("trang_thai", "HOAT_DONG").containsEntry("da", true);

        dangNhap(mail.toUpperCase(), mk); // đăng nhập bằng email, không phân biệt hoa thường
    }

    @Test
    void dangKyLai_emailDaHoatDong_cungThanVan_khongTaoTaiKhoanMoi_thuDaCoTaiKhoan() throws Exception {
        String mail = emailMoi();
        dangKyVaKichHoat(mail, matKhauMoi());
        long truoc = jdbc.queryForObject("SELECT count(*) FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, mail);
        String lanMot = postJson("/api/auth/dang-ky", Map.of("hoTen", "Khác", "email", mail.toUpperCase()), null)
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String emailKhac = emailMoi();
        String lanHai = postJson("/api/auth/dang-ky", Map.of("hoTen", "Khác", "email", emailKhac), null)
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        assertThat(lanMot).isEqualTo(lanHai);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, mail)).isEqualTo(truoc);
        assertThat(choThu(mail, 2).tieuDe()).isEqualTo("Bạn đã có tài khoản Lumor");
    }

    @Test
    void dangKyLai_emailDangChoXacThuc_thuMoi_maCuHetHieuLuc() throws Exception {
        String mail = emailMoi();
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null).andExpect(status().isAccepted());
        String maCu = maTrongThu(choThu(mail, 1));
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null).andExpect(status().isAccepted());
        String maMoi = maTrongThu(choThu(mail, 2));
        assertThat(maMoi).isNotEqualTo(maCu);
        postJson("/api/auth/xac-thuc-email/xem", Map.of("ma", maCu), null).andExpect(status().isBadRequest());
        postJson("/api/auth/xac-thuc-email/xem", Map.of("ma", maMoi), null).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, mail)).isEqualTo(1L);
    }

    @Test
    void dangKy_boQuaTruongMatKhau_taiKhoanChuaCoHash() throws Exception {
        String mail = emailMoi();
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail, "matKhau", "mat-khau-gui-lau-123"), null)
                .andExpect(status().isAccepted());
        assertThat(jdbc.queryForObject("SELECT mat_khau_hash FROM TAI_KHOAN WHERE lower(email) = ?", String.class, mail)).isNull();
        postJson("/api/auth/login", Map.of("dinhDanh", mail, "matKhau", "mat-khau-gui-lau-123"), null).andExpect(status().isUnauthorized());
    }

    @Test
    void ma_dungLan2_hetHan_sai_cungMotThongDiep400() throws Exception {
        String mail = emailMoi();
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null);
        String ma = maTrongThu(choThu(mail, 1));
        String mk = matKhauMoi();
        postJson("/api/auth/xac-thuc-email", Map.of("ma", ma, "matKhau", mk), null).andExpect(status().isOk());
        String daDung = postJson("/api/auth/xac-thuc-email", Map.of("ma", ma, "matKhau", mk), null)
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        String sai = postJson("/api/auth/xac-thuc-email", Map.of("ma", "khong-phai-ma", "matKhau", mk), null)
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();

        String mail2 = emailMoi();
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail2), null);
        String ma2 = maTrongThu(choThu(mail2, 1));
        jdbc.update("UPDATE MA_DUNG_MOT_LAN SET het_han = now() - interval '1 second' WHERE tai_khoan_id = (SELECT id FROM TAI_KHOAN WHERE lower(email) = ?)", mail2);
        String hetHan = postJson("/api/auth/xac-thuc-email", Map.of("ma", ma2, "matKhau", mk), null)
                .andExpect(status().isBadRequest()).andReturn().getResponse().getContentAsString();
        assertThat(daDung).isEqualTo(sai).isEqualTo(hetHan);
        // mã đặt lại mật khẩu không dùng được cho xác thực email
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM TAI_KHOAN WHERE lower(email) = ?", String.class, mail2)).isEqualTo("CHO_XAC_THUC");
    }

    @Test
    void matKhauNganBiTuChoi_vaMaConNguyenDeThuLai() throws Exception {
        String mail = emailMoi();
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null);
        String ma = maTrongThu(choThu(mail, 1));
        postJson("/api/auth/xac-thuc-email", Map.of("ma", ma, "matKhau", "ngan"), null).andExpect(status().isBadRequest());
        postJson("/api/auth/xac-thuc-email", Map.of("ma", ma, "matKhau", matKhauMoi()), null).andExpect(status().isOk());
    }

    @Test
    void dbChiChuaSha256_khongChuaTokenGoc() throws Exception {
        String mail = emailMoi();
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null);
        String ma = maTrongThu(choThu(mail, 1));
        List<String> hashes = jdbc.queryForList("SELECT ma_hash FROM MA_DUNG_MOT_LAN", String.class);
        String sha = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(ma.getBytes(StandardCharsets.UTF_8)));
        assertThat(hashes).contains(sha).doesNotContain(ma);
        assertThat(hashes).allMatch(h -> h.matches("[0-9a-f]{64}"));
    }

    // ---- quên / đặt lại mật khẩu ----

    @Test
    void quenMatKhau_emailKhongTonTai_202GiongHet_datLaiThiMoiToken401() throws Exception {
        String mail = emailMoi();
        String mk = matKhauMoi();
        dangKyVaKichHoat(mail, mk);
        long tk = jdbc.queryForObject("SELECT id FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, mail);
        long o1 = toChuc("O1", "HOAT_DONG"), o2 = toChuc("O2", "HOAT_DONG");
        TaiKhoanThu.them(jdbc, tk, "CHU", o1, null);
        TaiKhoanThu.them(jdbc, tk, "THO", o2, null);
        String tokenA = json.readTree(dangNhap(mail, mk)).path("token").asString();
        long ndB = jdbc.queryForObject("SELECT id FROM NGUOI_DUNG WHERE tai_khoan_id = ? AND to_chuc_id = ?", Long.class, tk, o2);
        String tokenB = json.readTree(postJson("/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", ndB), tokenA)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("token").asString();
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenA)).andExpect(status().isOk());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenB)).andExpect(status().isOk());

        String khongCo = postJson("/api/auth/quen-mat-khau", Map.of("email", emailMoi()), null)
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        String co = postJson("/api/auth/quen-mat-khau", Map.of("email", mail), null)
                .andExpect(status().isAccepted()).andReturn().getResponse().getContentAsString();
        assertThat(co).isEqualTo(khongCo);
        ThuGiaoDich thu = choThu(mail, 2); // thư 1 = xác thực, thư 2 = đặt lại
        assertThat(thu.tieuDe()).isEqualTo("Đặt lại mật khẩu Lumor");
        String ma = maTrongThu(thu);

        String mkMoi = matKhauMoi();
        postJson("/api/auth/dat-lai-mat-khau", Map.of("ma", ma, "matKhau", mkMoi), null).andExpect(status().isNoContent());
        postJson("/api/auth/dat-lai-mat-khau", Map.of("ma", ma, "matKhau", mkMoi), null).andExpect(status().isBadRequest());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenA)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tokenB)).andExpect(status().isUnauthorized());
        postJson("/api/auth/login", Map.of("dinhDanh", mail, "matKhau", mk), null).andExpect(status().isUnauthorized());
        dangNhap(mail, mkMoi);
    }

    @Test
    void quenMatKhau_taiKhoanChoXacThucKhongNhanThuDatLai() throws Exception {
        String mail = emailMoi();
        postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", mail), null);
        choThu(mail, 1);
        postJson("/api/auth/quen-mat-khau", Map.of("email", mail), null).andExpect(status().isAccepted());
        Thread.sleep(300);
        assertThat(soThu(mail)).isEqualTo(1);
    }

    // ---- đăng nhập ----

    @Test
    void dangNhap_email_dungSai_vaKhoaSau5LanSai() throws Exception {
        String mail = emailMoi();
        String mk = matKhauMoi();
        taiKhoanEmail(mail, mk);
        dangNhap(mail, mk);
        for (int i = 0; i < 5; i++) {
            postJson("/api/auth/login", Map.of("dinhDanh", mail, "matKhau", mk + "-sai"), null)
                    .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.thongBao").value("Email, số điện thoại hoặc mật khẩu không đúng"));
        }
        postJson("/api/auth/login", Map.of("dinhDanh", mail, "matKhau", mk), null).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.thongBao").value(org.hamcrest.Matchers.startsWith("Đăng nhập tạm thời bị khoá")));
    }

    @Test
    void dangNhap_soDienThoai_chiChoTaiKhoanCu_vaBiDanhSoDienThoaiCuaTrenTruongCu() throws Exception {
        String mkCu = matKhauMoi();
        long ndCu = TaiKhoanThu.tao(jdbc, "THO", 1L, hasher.hash(mkCu), null);
        String sdtCu = TaiKhoanThu.soDienThoai(jdbc, TaiKhoanThu.taiKhoanCua(jdbc, ndCu));
        // trường cũ "soDienThoai" là bí danh của dinhDanh
        postJson("/api/auth/login", Map.of("soDienThoai", sdtCu, "matKhau", mkCu), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.dangChon.nguoiDungId").value(ndCu));
        // SĐT liên hệ của tài khoản mới (có email) không đăng nhập được
        String mkMoi = matKhauMoi();
        taiKhoanEmail(emailMoi(), mkMoi); // so_dien_thoai = 0911222333
        postJson("/api/auth/login", Map.of("dinhDanh", "0911222333", "matKhau", mkMoi), null).andExpect(status().isUnauthorized());
    }

    @Test
    void dangNhap_0_1_2_thanhVien() throws Exception {
        String mk = matKhauMoi();
        // 0 thành viên
        String m0 = emailMoi();
        taiKhoanEmail(m0, mk);
        JsonNode r0 = json.readTree(dangNhap(m0, mk));
        assertThat(r0.path("dangChon").isNull()).isTrue();
        assertThat(claims(r0.path("token").asString()).has("nd")).isFalse();
        // 1 thành viên
        String m1 = emailMoi();
        long tk1 = taiKhoanEmail(m1, mk);
        long o = toChuc("Mot", "HOAT_DONG");
        long nd1 = TaiKhoanThu.them(jdbc, tk1, "QUAN_LY", o, null);
        JsonNode r1 = json.readTree(dangNhap(m1, mk));
        assertThat(r1.path("dangChon").path("nguoiDungId").asLong()).isEqualTo(nd1);
        assertThat(r1.path("dangChon").path("toChuc").path("ten").asString()).isEqualTo("Mot");
        assertThat(claims(r1.path("token").asString()).path("nd").asLong()).isEqualTo(nd1);
        // 2 thành viên: lấy thành viên có chon_luc mới nhất
        String m2 = emailMoi();
        long tk2 = taiKhoanEmail(m2, mk);
        long a = TaiKhoanThu.them(jdbc, tk2, "CHU", toChuc("A", "HOAT_DONG"), null);
        long b = TaiKhoanThu.them(jdbc, tk2, "THO", toChuc("B", "HOAT_DONG"), null);
        jdbc.update("UPDATE NGUOI_DUNG SET chon_luc = now() - interval '1 day' WHERE id = ?", a);
        jdbc.update("UPDATE NGUOI_DUNG SET chon_luc = now() WHERE id = ?", b);
        JsonNode r2 = json.readTree(dangNhap(m2, mk));
        assertThat(r2.path("dangChon").path("nguoiDungId").asLong()).isEqualTo(b);
        assertThat(r2.path("dangChon").path("vaiTro").asString()).isEqualTo("THO");
        // thành viên bị khoá / tổ chức bị khoá không được chọn
        jdbc.update("UPDATE NGUOI_DUNG SET trang_thai = 'BI_KHOA' WHERE id = ?", b);
        assertThat(json.readTree(dangNhap(m2, mk)).path("dangChon").path("nguoiDungId").asLong()).isEqualTo(a);
        jdbc.update("UPDATE TO_CHUC SET trang_thai = 'BI_KHOA' WHERE id = (SELECT to_chuc_id FROM NGUOI_DUNG WHERE id = ?)", a);
        assertThat(json.readTree(dangNhap(m2, mk)).path("dangChon").isNull()).isTrue();
    }

    // ---- token chưa chọn tổ chức, chuyển tổ chức, tạo tổ chức ----

    @Test
    void tokenKhongNd_chiNhomMucTaiKhoan_conLai403() throws Exception {
        String mail = emailMoi();
        String token = dangKyVaKichHoat(mail, matKhauMoi());
        mvc.perform(get("/api/toa-nha").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.ma").value("CHUA_CHON_TO_CHUC"));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.taiKhoan.email").value(mail)).andExpect(jsonPath("$.dangChon").value(nullValue()));
        mvc.perform(get("/api/tai-khoan/to-chuc").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        // token của tài khoản bị khoá không còn dùng được
        jdbc.update("UPDATE TAI_KHOAN SET trang_thai = 'BI_KHOA' WHERE lower(email) = ?", mail);
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token)).andExpect(status().isUnauthorized());
    }

    @Test
    void chuyenToChuc_chiThanhVienHoatDongCuaChinhMinh_conLai404() throws Exception {
        String mail = emailMoi(), mk = matKhauMoi();
        long tk = taiKhoanEmail(mail, mk);
        long o1 = toChuc("Một", "HOAT_DONG"), o2 = toChuc("Hai", "HOAT_DONG");
        long oKhoa = toChuc("Khoa", "BI_KHOA");
        long ndMot = TaiKhoanThu.them(jdbc, tk, "QUAN_LY", o1, null);
        long ndHai = TaiKhoanThu.them(jdbc, tk, "THO", o2, null);
        long ndTcKhoa = TaiKhoanThu.them(jdbc, tk, "CHU", oKhoa, null);
        long ndChoDuyet = TaiKhoanThu.them(jdbc, tk, "THO", toChuc("ChoDuyet", "HOAT_DONG"), null);
        jdbc.update("UPDATE NGUOI_DUNG SET trang_thai = 'CHO_DUYET' WHERE id = ?", ndChoDuyet);
        long ndBiKhoa = TaiKhoanThu.them(jdbc, tk, "THO", toChuc("BiKhoa", "HOAT_DONG"), null);
        jdbc.update("UPDATE NGUOI_DUNG SET trang_thai = 'BI_KHOA' WHERE id = ?", ndBiKhoa);
        long ndNguoiKhac = TaiKhoanThu.tao(jdbc, "CHU", o1);
        String token = json.readTree(dangNhap(mail, mk)).path("token").asString();

        JsonNode moi = json.readTree(postJson("/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", ndHai), token)
                .andExpect(status().isOk()).andExpect(jsonPath("$.dangChon.vaiTro").value("THO"))
                .andExpect(jsonPath("$.dangChon.toChuc.ten").value("Hai")).andReturn().getResponse().getContentAsString());
        JsonNode c = claims(moi.path("token").asString());
        assertThat(c.path("nd").asLong()).isEqualTo(ndHai);
        assertThat(c.path("to_chuc_id").asLong()).isEqualTo(o2);
        assertThat(c.path("vai").asString()).isEqualTo("THO");
        postJson("/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", ndMot), moi.path("token").asString()).andExpect(status().isOk());

        for (long khong : new long[]{ndNguoiKhac, ndTcKhoa, ndChoDuyet, ndBiKhoa, 987654321L}) {
            postJson("/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", khong), token).andExpect(status().isNotFound());
        }
        // danh sách hiện đủ, kể cả tổ chức tạm khoá
        mvc.perform(get("/api/tai-khoan/to-chuc").header("Authorization", "Bearer " + token)).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[?(@.nguoiDungId == %d)].toChucBiKhoa".formatted(ndTcKhoa)).value(true))
                .andExpect(jsonPath("$[?(@.nguoiDungId == %d)].trangThai".formatted(ndChoDuyet)).value("CHO_DUYET"));
    }

    @Test
    void taoToChuc_toChucMoiVaChu_tokenCoNd_nhatKy() throws Exception {
        String mail = emailMoi();
        String token = dangKyVaKichHoat(mail, matKhauMoi());
        String body = postJson("/api/to-chuc", Map.of("ten", "Nhà trọ Hoa Sữa Đà Nẵng"), token).andExpect(status().isOk())
                .andExpect(jsonPath("$.dangChon.vaiTro").value("CHU")).andExpect(jsonPath("$.dangChon.toChuc.ten").value("Nhà trọ Hoa Sữa Đà Nẵng"))
                .andReturn().getResponse().getContentAsString();
        JsonNode r = json.readTree(body);
        long toChucId = r.path("dangChon").path("toChuc").path("id").asLong();
        assertThat(jdbc.queryForObject("SELECT ma FROM TO_CHUC WHERE id = ?", String.class, toChucId)).matches("nha-tro-hoa-sua-da-nang-[a-z0-9]{4}");
        assertThat(jdbc.queryForObject("SELECT vai_tro || '/' || trang_thai FROM NGUOI_DUNG WHERE id = ?", String.class,
                r.path("dangChon").path("nguoiDungId").asLong())).isEqualTo("CHU/HOAT_DONG");
        JsonNode c = claims(r.path("token").asString());
        assertThat(c.path("nd").asLong()).isEqualTo(r.path("dangChon").path("nguoiDungId").asLong());
        assertThat(c.path("to_chuc_id").asLong()).isEqualTo(toChucId);
        mvc.perform(get("/api/toa-nha").header("Authorization", "Bearer " + r.path("token").asString())).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NHAT_KY_THAO_TAC WHERE hanh_dong = 'TAO_TO_CHUC' AND doi_tuong = ?", Long.class, "TO_CHUC:" + toChucId)).isEqualTo(1L);
        postJson("/api/to-chuc", Map.of("ten", "  "), token).andExpect(status().isBadRequest());
    }

    // ---- dọn đăng ký bỏ dở ----

    @Test
    void donDangKyBoDo_xoaChoXacThucQuaBayNgayChuaCoThanhVien() throws Exception {
        String cu = emailMoi(), moi = emailMoi(), coThanhVien = emailMoi();
        for (String m : List.of(cu, moi, coThanhVien)) {
            postJson("/api/auth/dang-ky", Map.of("hoTen", "Thu", "email", m), null);
            choThu(m, 1);
        }
        jdbc.update("UPDATE TAI_KHOAN SET tao_luc = now() - interval '8 days' WHERE lower(email) IN (?, ?)", cu, coThanhVien);
        long tkCoTv = jdbc.queryForObject("SELECT id FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, coThanhVien);
        TaiKhoanThu.them(jdbc, tkCoTv, "QTHT", null, null);
        jdbc.update("INSERT INTO LAN_DANG_NHAP_SAI(so_dien_thoai_key, nguoi_dung_id, thoi_diem) VALUES (?, (SELECT id FROM TAI_KHOAN WHERE lower(email) = ?), now())", "e:" + cu, cu);
        assertThat(donDep.don()).isGreaterThanOrEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, cu)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, moi)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM TAI_KHOAN WHERE lower(email) = ?", Long.class, coThanhVien)).isEqualTo(1L);
    }

    @Autowired DonDepDangKyBoDo donDep;

    // ---- thời gian phản hồi ----

    @Test
    void quenMatKhau_coVaKhongCoEmail_chenhTrungVi_duoi20ms() throws Exception {
        List<String> co = new java.util.ArrayList<>();
        for (int i = 0; i < 20; i++) {
            String m = emailMoi();
            taiKhoanEmail(m, matKhauMoi());
            co.add(m);
        }
        for (int i = 0; i < 5; i++) postJson("/api/auth/quen-mat-khau", Map.of("email", emailMoi()), null); // khởi động JIT
        long[] tCo = new long[20], tKhong = new long[20];
        for (int i = 0; i < 20; i++) {
            long t0 = System.nanoTime();
            postJson("/api/auth/quen-mat-khau", Map.of("email", co.get(i)), null).andExpect(status().isAccepted());
            tCo[i] = System.nanoTime() - t0;
            t0 = System.nanoTime();
            postJson("/api/auth/quen-mat-khau", Map.of("email", emailMoi()), null).andExpect(status().isAccepted());
            tKhong[i] = System.nanoTime() - t0;
        }
        java.util.Arrays.sort(tCo);
        java.util.Arrays.sort(tKhong);
        double chenhMs = Math.abs(tCo[10] - tKhong[10]) / 1e6;
        System.out.printf("QUEN_MAT_KHAU trung vi co email=%.2f ms, khong co email=%.2f ms, chenh=%.2f ms%n", tCo[10] / 1e6, tKhong[10] / 1e6, chenhMs);
        assertThat(chenhMs).isLessThan(20.0);
    }
}
