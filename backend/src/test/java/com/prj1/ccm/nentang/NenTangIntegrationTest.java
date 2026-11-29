package com.prj1.ccm.nentang;

import com.prj1.ccm.auth.JwtTokenService;
import com.prj1.ccm.auth.NguoiDungRepository;
import com.prj1.ccm.email.HopThuDev;
import com.prj1.ccm.support.HaiToChucFixture;
import com.prj1.ccm.support.TaiKhoanThu;
import com.prj1.ccm.support.TestPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** S3: QTHT nền tảng (spec §7): số đếm, khoá tổ chức, lệnh khởi tạo QTHT. */
@Testcontainers
@SpringBootTest(properties = "app.nhac-tien.enabled=false")
@AutoConfigureMockMvc
class NenTangIntegrationTest {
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
    @Autowired NenTangService nenTang;
    @Autowired com.prj1.ccm.email.EmailGiaoDich email;

    private MockHttpServletResponse goi(String method, String url, Object body, String token) throws Exception {
        var rb = request(HttpMethod.valueOf(method), url);
        if (token != null) rb = rb.header("Authorization", "Bearer " + token);
        if (body != null) rb = rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb).andReturn().getResponse();
    }

    private String qtht(HaiToChucFixture f) {
        return f.token(TaiKhoanThu.tao(jdbc, "QTHT", null));
    }

    @Test
    void danhSachToChuc_chiSoDem_khongCoTenToaNguoiThue_vaChiQtht() throws Exception {
        var f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo);
        String qtht = qtht(f);
        MockHttpServletResponse r = goi("GET", "/api/nen-tang/to-chuc", null, qtht);
        assertThat(r.getStatus()).isEqualTo(200);
        String body = r.getContentAsString();
        // fixture đặt marker vào tên toà, người thuê, dịch vụ, sự cố...; tên tổ chức không được dùng để dò (chỉ tên tổ chức được phép hiện)
        String tenToaA = jdbc.queryForObject("SELECT ten FROM TOA_NHA WHERE id = ?", String.class, f.a.toaNhaId());
        String tenNtA = jdbc.queryForObject("SELECT ho_ten FROM NGUOI_THUE WHERE id = ?", String.class, f.a.nguoiThueId());
        assertThat(body).doesNotContain(tenToaA).doesNotContain(tenNtA).doesNotContain("Su co").doesNotContain("0908000000");
        JsonNode a = null;
        for (JsonNode d : json.readTree(body)) if (d.path("id").asLong() == f.a.id()) a = d;
        assertThat(a).isNotNull();
        assertThat(a.path("soToaNha").asLong()).isEqualTo(1);
        assertThat(a.path("soPhong").asLong()).isEqualTo(2);
        assertThat(a.path("thanhVienTheoVai").path("CHU").asLong()).isEqualTo(1);
        assertThat(a.path("thanhVienTheoVai").path("NGUOI_THUE").asLong()).isEqualTo(3); // NT, M3, M4
        assertThat(a.path("trangThai").asString()).isEqualTo("HOAT_DONG");
        assertThat(goi("GET", "/api/nen-tang/to-chuc?trangThai=BI_KHOA", null, qtht).getContentAsString()).doesNotContain("\"id\":" + f.a.id() + ",");
        assertThat(goi("GET", "/api/nen-tang/to-chuc?q=" + f.b.id() + "&trangThai=BAY", null, qtht).getStatus()).isEqualTo(400);
        // vai khác 403
        for (String vai : List.of("CHU", "QL", "THO", "NT")) {
            assertThat(goi("GET", "/api/nen-tang/to-chuc", null, f.token(f.a.thanhVien().get(vai))).getStatus()).as(vai).isEqualTo(403);
            assertThat(goi("GET", "/api/nen-tang/so-lieu", null, f.token(f.a.thanhVien().get(vai))).getStatus()).as(vai).isEqualTo(403);
            assertThat(goi("POST", "/api/nen-tang/to-chuc/" + f.a.id() + "/khoa", Map.of("lyDo", "x"), f.token(f.a.thanhVien().get(vai))).getStatus()).as(vai).isEqualTo(403);
        }
        JsonNode sl = json.readTree(goi("GET", "/api/nen-tang/so-lieu", null, qtht).getContentAsString());
        assertThat(sl.path("toChucTheoTrangThai").path("HOAT_DONG").asLong()).isGreaterThanOrEqualTo(3); // Demo, A, B
        assertThat(sl.path("toChucMoi7Ngay").asLong()).isGreaterThanOrEqualTo(2);
    }

    @Test
    void khoaToChuc_chuToChucDo403_taiKhoanVanChuyenSangToChucKhac_moKhoaTraLai() throws Exception {
        var f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo);
        String qtht = qtht(f);
        String chuA = f.token(f.a.thanhVien().get("CHU"));
        long m1a = f.a.thanhVien().get("M1"), m1b = f.b.thanhVien().get("M1");
        String m1TokenA = f.token(m1a);
        assertThat(goi("GET", "/api/toa-nha", null, chuA).getStatus()).isEqualTo(200);
        assertThat(goi("POST", "/api/nen-tang/to-chuc/" + f.a.id() + "/khoa", Map.of(), qtht).getStatus()).isEqualTo(400); // thiếu lý do
        assertThat(goi("POST", "/api/nen-tang/to-chuc/" + f.a.id() + "/khoa", Map.of("lyDo", "Vi pham"), qtht).getStatus()).isEqualTo(204);
        MockHttpServletResponse r = goi("GET", "/api/toa-nha", null, chuA);
        assertThat(r.getStatus()).isEqualTo(403);
        assertThat(r.getContentAsString()).contains("TO_CHUC_BI_KHOA");
        assertThat(goi("GET", "/api/toa-nha", null, m1TokenA).getContentAsString()).contains("TO_CHUC_BI_KHOA");
        // M1 vẫn vào được B: chuyển bằng token mức tài khoản; sang A (đang khoá) -> 404
        long tk = TaiKhoanThu.taiKhoanCua(jdbc, m1a);
        String tkToken = tokens.createTokenTaiKhoan(tk, 0);
        assertThat(goi("POST", "/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", m1a), tkToken).getStatus()).isEqualTo(404);
        MockHttpServletResponse sang = goi("POST", "/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", m1b), tkToken);
        assertThat(sang.getStatus()).isEqualTo(200);
        assertThat(goi("GET", "/api/toa-nha", null, json.readTree(sang.getContentAsString()).path("token").asString()).getStatus()).isEqualTo(200);
        assertThat(goi("GET", "/api/nen-tang/to-chuc?trangThai=BI_KHOA", null, qtht).getContentAsString()).contains("Vi pham");
        assertThat(goi("GET", "/api/toa-nha", null, f.token(f.b.thanhVien().get("CHU"))).getStatus()).isEqualTo(200); // B không bị ảnh hưởng

        assertThat(goi("POST", "/api/nen-tang/to-chuc/" + f.a.id() + "/mo-khoa", null, qtht).getStatus()).isEqualTo(204);
        assertThat(goi("GET", "/api/toa-nha", null, chuA).getStatus()).isEqualTo(200);
        assertThat(goi("POST", "/api/nen-tang/to-chuc/987654321/khoa", Map.of("lyDo", "x"), qtht).getStatus()).isEqualTo(404);
        // nhật ký nền tảng: to_chuc_id NULL
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NHAT_KY_THAO_TAC WHERE hanh_dong = 'KHOA_TO_CHUC' AND to_chuc_id IS NULL", Integer.class)).isEqualTo(2);
    }

    @Test
    void lenhKhoiTaoQtht_chayHaiLanKhongTaoTrung_linkMoiVoHieuHoaLinkCu_kichHoatXongKhongCapLai() throws Exception {
        String mail = "qtht" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        String lan1 = nenTang.khoiTaoQtht(mail).orElseThrow();
        String lan2 = nenTang.khoiTaoQtht(mail.toUpperCase()).orElseThrow();
        assertThat(lan1).contains("/xac-thuc-email#ma=").isNotEqualTo(lan2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM TAI_KHOAN WHERE lower(email) = ?", Integer.class, mail)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NGUOI_DUNG nd JOIN TAI_KHOAN tk ON tk.id = nd.tai_khoan_id WHERE lower(tk.email) = ? AND nd.vai_tro = 'QTHT' AND nd.to_chuc_id IS NULL",
                Integer.class, mail)).isEqualTo(1);
        assertThat(goi("POST", "/api/auth/xac-thuc-email", Map.of("ma", lan1.substring(lan1.indexOf("#ma=") + 4), "matKhau", "mat-khau-dai-123"), null).getStatus()).isEqualTo(400);
        MockHttpServletResponse r = goi("POST", "/api/auth/xac-thuc-email", Map.of("ma", lan2.substring(lan2.indexOf("#ma=") + 4), "matKhau", "mat-khau-dai-123"), null);
        assertThat(r.getStatus()).isEqualTo(200);
        JsonNode kq = json.readTree(r.getContentAsString());
        assertThat(kq.path("dangChon").path("vaiTro").asString()).isEqualTo("QTHT");
        assertThat(goi("GET", "/api/nen-tang/so-lieu", null, kq.path("token").asString()).getStatus()).isEqualTo(200);
        assertThat(nenTang.khoiTaoQtht(mail)).isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NGUOI_DUNG nd JOIN TAI_KHOAN tk ON tk.id = nd.tai_khoan_id WHERE lower(tk.email) = ?", Integer.class, mail)).isEqualTo(1);
        assertThat(email).isInstanceOf(HopThuDev.class);
    }
}
