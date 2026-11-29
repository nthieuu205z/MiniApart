package com.prj1.ccm.thanhvien;

import com.prj1.ccm.auth.JwtTokenService;
import com.prj1.ccm.auth.NguoiDungRepository;
import com.prj1.ccm.auth.TaiKhoanService;
import com.prj1.ccm.email.EmailGiaoDich;
import com.prj1.ccm.email.HopThuDev;
import com.prj1.ccm.email.ThuGiaoDich;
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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/** S3: thành viên (spec §4.2, §4.3, §3): mời bằng email, nhận/từ chối, duyệt, đổi toà, khoá, cấp lại mật khẩu. */
@Testcontainers
@SpringBootTest(properties = "app.nhac-tien.enabled=false")
@AutoConfigureMockMvc
class ThanhVienIntegrationTest {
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
    @Autowired JwtTokenService tokens;
    @Autowired NguoiDungRepository thanhVienRepo;
    @Autowired EmailGiaoDich email;
    @Autowired TaiKhoanService taiKhoanService;

    private HaiToChucFixture f;

    private HaiToChucFixture fx() {
        return f == null ? f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo) : f;
    }

    private MockHttpServletResponse goi(String method, String url, Object body, String token) throws Exception {
        var rb = request(HttpMethod.valueOf(method), url);
        if (token != null) rb = rb.header("Authorization", "Bearer " + token);
        if (body != null) rb = rb.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(rb).andReturn().getResponse();
    }

    private String chu() {
        return fx().token(fx().a.thanhVien().get("CHU"));
    }

    private String mailMoi() {
        return "m" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    private long taiKhoan(String mail, String hoTen) {
        return TaiKhoanThu.taoTaiKhoanEmail(jdbc, hoTen, mail, "x");
    }

    private String tkToken(long id) {
        return tokens.createTokenTaiKhoan(id, 0);
    }

    private MockHttpServletResponse moi(String mail, String vai) throws Exception {
        return goi("POST", "/api/thanh-vien/moi", Map.of("email", mail, "vaiTro", vai), chu());
    }

    private ThuGiaoDich choThu(String den) throws Exception {
        HopThuDev hop = (HopThuDev) email;
        for (int i = 0; i < 100 && hop.thuCuoiCho(den) == null; i++) Thread.sleep(50);
        assertThat(hop.thuCuoiCho(den)).as("thư tới " + den).isNotNull();
        return hop.thuCuoiCho(den);
    }

    @Test
    void moiBangEmail_coTaiKhoanVaChuaCo_thanGiongHet_thoiGianChenhTrungVi_duoi20ms() throws Exception {
        var a = fx().a;
        List<String> coTk = new ArrayList<>(), chuaCo = new ArrayList<>();
        for (int i = 0; i < 24; i++) {
            String m = mailMoi();
            taiKhoan(m, "Ten That Co Tai Khoan " + i);
            coTk.add(m);
            chuaCo.add(mailMoi());
        }
        for (int i = 0; i < 4; i++) { // làm nóng
            moi(coTk.get(20 + i), "THO");
            moi(chuaCo.get(20 + i), "THO");
        }
        List<Long> tCo = new ArrayList<>(), tChua = new ArrayList<>();
        String thanDau = null;
        for (int i = 0; i < 20; i++) {
            long t0 = System.nanoTime();
            MockHttpServletResponse r1 = moi(coTk.get(i), "THO");
            tCo.add(System.nanoTime() - t0);
            t0 = System.nanoTime();
            MockHttpServletResponse r2 = moi(chuaCo.get(i), "THO");
            tChua.add(System.nanoTime() - t0);
            assertThat(r1.getStatus()).isEqualTo(202);
            assertThat(r2.getStatus()).isEqualTo(202);
            assertThat(r1.getContentAsString()).isEqualTo(r2.getContentAsString()).isEqualTo("{\"daGui\":true}");
            thanDau = r1.getContentAsString();
        }
        Collections.sort(tCo);
        Collections.sort(tChua);
        double chenhMs = Math.abs(tCo.get(10) - tChua.get(10)) / 1e6;
        System.out.println("MOI_EMAIL: trung vi co tai khoan " + tCo.get(10) / 1e6 + " ms, chua co " + tChua.get(10) / 1e6 + " ms, chenh " + chenhMs + " ms");
        assertThat(chenhMs).as("chênh lệch trung vị").isLessThan(20);

        // danh sách: hai lời mời cùng dạng, không họ tên, không id
        JsonNode ds = json.readTree(goi("GET", "/api/thanh-vien?trangThai=CHO_NHAN", null, chu()).getContentAsString());
        JsonNode co = null, chua = null;
        for (JsonNode d : ds) {
            if (d.path("emailChe").asString().equals(coTk.get(0).charAt(0) + "***" + coTk.get(0).substring(coTk.get(0).indexOf('@')))) co = d;
            if (d.path("emailChe").asString().equals(chuaCo.get(0).charAt(0) + "***" + chuaCo.get(0).substring(chuaCo.get(0).indexOf('@')))) chua = d;
        }
        assertThat(co).isNotNull();
        assertThat(chua).isNotNull();
        assertThat(co.propertyNames()).containsExactlyElementsOf(chua.propertyNames().stream().toList());
        for (JsonNode d : new JsonNode[]{co, chua}) {
            assertThat(d.path("trangThai").asString()).isEqualTo("CHO_NHAN");
            assertThat(d.path("vaiTro").asString()).isEqualTo("THO");
            assertThat(d.path("hoTen").isNull()).isTrue();
            assertThat(d.path("id").isNull()).isTrue();
        }
        assertThat(ds.toString()).doesNotContain("Ten That Co Tai Khoan");
        assertThat(thanDau).isNotNull();
    }

    @Test
    void nguoiCoTaiKhoanBamNhan_thanhHoatDongVaCoToken_tuChoiXoaHang() throws Exception {
        String mail = mailMoi();
        long tk = taiKhoan(mail, "Nguoi Co Tai Khoan");
        assertThat(moi(mail, "THO").getStatus()).isEqualTo(202);
        assertThat(choThu(mail).tieuDe()).contains("mời bạn vào Lumor");
        JsonNode dsToChuc = json.readTree(goi("GET", "/api/tai-khoan/to-chuc", null, tkToken(tk)).getContentAsString());
        assertThat(dsToChuc).hasSize(1);
        assertThat(dsToChuc.get(0).path("trangThai").asString()).isEqualTo("CHO_NHAN");
        long id = dsToChuc.get(0).path("nguoiDungId").asLong();
        assertThat(goi("POST", "/api/auth/chuyen-to-chuc", Map.of("nguoiDungId", id), tkToken(tk)).getStatus()).isEqualTo(404); // chưa nhận
        MockHttpServletResponse nhan = goi("POST", "/api/tai-khoan/loi-moi/" + id + "/nhan", null, tkToken(tk));
        assertThat(nhan.getStatus()).isEqualTo(200);
        String token = json.readTree(nhan.getContentAsString()).path("token").asString();
        assertThat(goi("GET", "/api/auth/me", null, token).getContentAsString()).contains("ORG_A_MARKER").contains("\"THO\"");
        assertThat(goi("POST", "/api/tai-khoan/loi-moi/" + id + "/nhan", null, tkToken(tk)).getStatus()).isEqualTo(404); // đã nhận

        String mail2 = mailMoi();
        long tk2 = taiKhoan(mail2, "Nguoi Tu Choi");
        moi(mail2, "THO");
        long id2 = json.readTree(goi("GET", "/api/tai-khoan/to-chuc", null, tkToken(tk2)).getContentAsString()).get(0).path("nguoiDungId").asLong();
        assertThat(goi("POST", "/api/tai-khoan/loi-moi/" + id + "/tu-choi", null, tkToken(tk2)).getStatus()).isEqualTo(404); // lời mời của người khác
        assertThat(goi("POST", "/api/tai-khoan/loi-moi/" + id2 + "/tu-choi", null, tkToken(tk2)).getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NGUOI_DUNG WHERE id = ?", Integer.class, id2)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NHAT_KY_THAO_TAC WHERE hanh_dong = 'NHAN_LOI_MOI' AND doi_tuong = ?", Integer.class, "NGUOI_DUNG:" + id)).isEqualTo(1);
    }

    @Test
    void nguoiChuaCoTaiKhoan_dangKyXacThucEmail_thayCHO_NHAN_roiNhan() throws Exception {
        String mail = mailMoi();
        assertThat(moi(mail, "QUAN_LY").getStatus()).isEqualTo(400); // QL cần toaNhaId
        assertThat(goi("POST", "/api/thanh-vien/moi", Map.of("email", mail, "vaiTro", "QUAN_LY", "toaNhaId", fx().a.toaNhaId()), chu()).getStatus()).isEqualTo(202);
        assertThat(choThu(mail).tieuDe()).contains("mời bạn dùng Lumor");
        taiKhoanService.dangKy("Nguoi Moi", mail, null);
        // thư mời và thư xác thực cùng tới địa chỉ này: lấy link của thư xác thực
        String ma = null;
        for (int i = 0; i < 100 && ma == null; i++) {
            for (ThuGiaoDich t : ((HopThuDev) email).thuGanNhat()) {
                Matcher mm = MA.matcher(t.text());
                if (t.den().equalsIgnoreCase(mail) && t.tieuDe().contains("Xác nhận email") && mm.find()) ma = mm.group(1);
            }
            if (ma == null) Thread.sleep(50);
        }
        assertThat(ma).isNotNull();
        JsonNode kq = json.readTree(goi("POST", "/api/auth/xac-thuc-email", Map.of("ma", ma, "matKhau", "mat-khau-dai-123"), null).getContentAsString());
        JsonNode ds = json.readTree(goi("GET", "/api/tai-khoan/to-chuc", null, kq.path("token").asString()).getContentAsString());
        assertThat(ds).hasSize(1);
        assertThat(ds.get(0).path("trangThai").asString()).isEqualTo("CHO_NHAN");
        assertThat(ds.get(0).path("vaiTro").asString()).isEqualTo("QUAN_LY");
        assertThat(jdbc.queryForObject("SELECT so_lan_da_dung FROM MA_THAM_GIA WHERE lower(email_rang_buoc) = ?", Integer.class, mail)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM PHAN_QUYEN_TOA WHERE nguoi_dung_id = ?", Integer.class, ds.get(0).path("nguoiDungId").asLong())).isEqualTo(1);
        long id = ds.get(0).path("nguoiDungId").asLong();
        assertThat(goi("POST", "/api/tai-khoan/loi-moi/" + id + "/nhan", null, kq.path("token").asString()).getStatus()).isEqualTo(200);
    }

    @Test
    void khoaThanhVienOChuA_tokenMOChuAMat_tokenMOChuBVan2xx_khongKhoaChinhMinh() throws Exception {
        var a = fx().a;
        long m1a = a.thanhVien().get("M1"), m1b = fx().b.thanhVien().get("M1");
        String tokenA = fx().token(m1a), tokenB = fx().token(m1b);
        assertThat(goi("GET", "/api/toa-nha", null, tokenA).getStatus()).isEqualTo(200);
        assertThat(goi("POST", "/api/thanh-vien/" + m1a + "/khoa", null, chu()).getStatus()).isEqualTo(204);
        assertThat(goi("GET", "/api/toa-nha", null, tokenA).getStatus()).isIn(401, 403);
        assertThat(goi("GET", "/api/toa-nha", null, tokenB).getStatus()).isEqualTo(200);
        assertThat(goi("POST", "/api/thanh-vien/" + m1a + "/khoa", null, chu()).getStatus()).isEqualTo(409);
        assertThat(goi("POST", "/api/thanh-vien/" + a.thanhVien().get("CHU") + "/khoa", null, chu()).getStatus()).isEqualTo(400);
        assertThat(goi("POST", "/api/thanh-vien/" + m1b + "/khoa", null, chu()).getStatus()).isEqualTo(404); // thành viên của tổ chức B
        assertThat(goi("POST", "/api/thanh-vien/" + m1a + "/mo-khoa", null, chu()).getStatus()).isEqualTo(204);
        assertThat(goi("GET", "/api/toa-nha", null, tokenA).getStatus()).as("token cũ không sống lại").isIn(401, 403);
        assertThat(goi("GET", "/api/toa-nha", null, fx().token(m1a)).getStatus()).isEqualTo(200);
    }

    @Test
    void duyetTuChoiDoiToa_chiChu_vaKhongVuotToChuc() throws Exception {
        var a = fx().a;
        long ql = a.thanhVien().get("QL");
        // chờ duyệt: tạo bằng mã QL
        String ma = json.readTree(goi("POST", "/api/ma-tham-gia", Map.of("vaiTro", "QUAN_LY", "toaNhaId", a.toaNhaId()), chu()).getContentAsString()).path("ma").asString();
        long t1 = taiKhoan(mailMoi(), "Cho duyet 1"), t2 = taiKhoan(mailMoi(), "Cho duyet 2");
        for (String lan : List.of("1", "2")) {
            long tk = lan.equals("1") ? t1 : t2;
            String ma2 = lan.equals("1") ? ma : json.readTree(goi("POST", "/api/ma-tham-gia", Map.of("vaiTro", "QUAN_LY", "toaNhaId", a.toaNhaId()), chu()).getContentAsString()).path("ma").asString();
            assertThat(goi("POST", "/api/tham-gia", Map.of("ma", ma2), tkToken(tk)).getStatus()).isEqualTo(200);
        }
        long id1 = jdbc.queryForObject("SELECT id FROM NGUOI_DUNG WHERE tai_khoan_id = ?", Long.class, t1);
        long id2 = jdbc.queryForObject("SELECT id FROM NGUOI_DUNG WHERE tai_khoan_id = ?", Long.class, t2);
        String choDuyet = goi("GET", "/api/thanh-vien?trangThai=CHO_DUYET", null, chu()).getContentAsString();
        assertThat(choDuyet).contains("Cho duyet 1").contains("Cho duyet 2").doesNotContain("ORG_B_MARKER");
        // quyền: QL 403; CHU tổ chức B 404; không phải CHO_DUYET 404
        assertThat(goi("POST", "/api/thanh-vien/" + id1 + "/duyet", null, fx().token(ql)).getStatus()).isEqualTo(403);
        assertThat(goi("POST", "/api/thanh-vien/" + id1 + "/duyet", null, fx().token(fx().b.thanhVien().get("CHU"))).getStatus()).isEqualTo(404);
        assertThat(goi("POST", "/api/thanh-vien/" + ql + "/duyet", null, chu()).getStatus()).isEqualTo(404);
        assertThat(goi("GET", "/api/thanh-vien", null, fx().token(ql)).getStatus()).isEqualTo(403);
        assertThat(goi("GET", "/api/thanh-vien?trangThai=BAY", null, chu()).getStatus()).isEqualTo(400);

        assertThat(goi("POST", "/api/thanh-vien/" + id1 + "/duyet", null, chu()).getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM NGUOI_DUNG WHERE id = ?", String.class, id1)).isEqualTo("HOAT_DONG");
        assertThat(goi("POST", "/api/thanh-vien/" + id2 + "/tu-choi", null, chu()).getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NGUOI_DUNG WHERE id = ?", Integer.class, id2)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM PHAN_QUYEN_TOA WHERE nguoi_dung_id = ?", Integer.class, id2)).isZero();

        // đổi toà: tăng phiên bản token, toà của B -> 404, người không phải QL -> 400
        long toa2 = jdbc.queryForObject("INSERT INTO TOA_NHA(to_chuc_id, ma_toa, ten, dia_chi, so_tang, ngay_chot_so, so_ngay_han_tt, tk_ngan_hang, nguong_that_thoat, ma_ngan_hang) "
                + "VALUES (?, 'TA3', 'Toa ba', 'HN', 3, 25, 7, '9704000000000001', 100000, '970422') RETURNING id", Long.class, a.id());
        String tokenCu = fx().token(ql);
        assertThat(goi("GET", "/api/toa-nha", null, tokenCu).getStatus()).isEqualTo(200);
        assertThat(goi("PUT", "/api/thanh-vien/" + ql + "/toa-nha", Map.of("toaNhaIds", List.of(fx().b.toaNhaId())), chu()).getStatus()).isEqualTo(404);
        assertThat(goi("PUT", "/api/thanh-vien/" + a.thanhVien().get("THO") + "/toa-nha", Map.of("toaNhaIds", List.of(a.toaNhaId())), chu()).getStatus()).isEqualTo(400);
        assertThat(goi("PUT", "/api/thanh-vien/" + ql + "/toa-nha", Map.of("toaNhaIds", List.of(toa2)), chu()).getStatus()).isEqualTo(204);
        assertThat(jdbc.queryForList("SELECT toa_nha_id FROM PHAN_QUYEN_TOA WHERE nguoi_dung_id = ?", Long.class, ql)).containsExactly(toa2);
        assertThat(goi("GET", "/api/toa-nha", null, tokenCu).getStatus()).isIn(401, 403);
        assertThat(goi("GET", "/api/toa-nha/" + a.toaNhaId() + "/pccc", null, fx().token(ql)).getStatus()).isEqualTo(403); // mất quyền toà cũ
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NHAT_KY_THAO_TAC WHERE hanh_dong IN ('DUYET_THANH_VIEN','TU_CHOI_THANH_VIEN','DOI_TOA_THANH_VIEN')", Integer.class)).isEqualTo(3);
    }

    @Test
    void capLaiMatKhau_chiTaiKhoanCuKhongEmailMaMoiThanhVienODayCuaToChucNguoiCap() throws Exception {
        var a = fx().a;
        long nt = a.thanhVien().get("NT"), tho = a.thanhVien().get("THO");
        JsonNode r = json.readTree(goi("POST", "/api/thanh-vien/" + nt + "/cap-lai-mat-khau", null, chu()).getContentAsString());
        String lienKet = r.path("lienKet").asString();
        assertThat(lienKet).contains("/dat-lai-mat-khau#ma=");
        String ma = lienKet.substring(lienKet.indexOf("#ma=") + 4);
        assertThat(goi("POST", "/api/auth/dat-lai-mat-khau", Map.of("ma", ma, "matKhau", "mat-khau-moi-123"), null).getStatus()).isIn(200, 204);
        String sdt = TaiKhoanThu.soDienThoai(jdbc, TaiKhoanThu.taiKhoanCua(jdbc, nt));
        JsonNode dn = json.readTree(goi("POST", "/api/auth/login", Map.of("dinhDanh", sdt, "matKhau", "mat-khau-moi-123"), null).getContentAsString());
        assertThat(dn.path("dangChon").path("nguoiDungId").asLong()).isEqualTo(nt);
        // QL: người thuê trong toà được giao OK, thợ (không phải người thuê) 404
        String ql = fx().token(a.thanhVien().get("QL"));
        assertThat(goi("POST", "/api/thanh-vien/" + nt + "/cap-lai-mat-khau", null, ql).getStatus()).isEqualTo(200);
        assertThat(goi("POST", "/api/thanh-vien/" + tho + "/cap-lai-mat-khau", null, ql).getStatus()).isEqualTo(404);
        // tài khoản hai nơi (M1) hoặc có email, hoặc thành viên tổ chức khác -> 404; chủ tổ chức khác -> 404
        assertThat(goi("POST", "/api/thanh-vien/" + a.thanhVien().get("M1") + "/cap-lai-mat-khau", null, chu()).getStatus()).isEqualTo(404);
        long coEmail = TaiKhoanThu.them(jdbc, taiKhoan(mailMoi(), "Co email"), "THO", a.id(), null);
        assertThat(goi("POST", "/api/thanh-vien/" + coEmail + "/cap-lai-mat-khau", null, chu()).getStatus()).isEqualTo(404);
        assertThat(goi("POST", "/api/thanh-vien/" + nt + "/cap-lai-mat-khau", null, fx().token(fx().b.thanhVien().get("CHU"))).getStatus()).isEqualTo(404);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM NHAT_KY_THAO_TAC WHERE hanh_dong = 'CAP_LAI_MAT_KHAU'", Integer.class)).isEqualTo(2);
    }

    @Test
    void QTHT_khongChamDuocEndpointNghiepVu_vaVaiTroChiChoChu() throws Exception {
        long qtht = TaiKhoanThu.tao(jdbc, "QTHT", null);
        String token = fx().token(qtht);
        for (String url : List.of("/api/toa-nha", "/api/hop-dong", "/api/nhat-ky-thao-tac", "/api/thanh-vien", "/api/ma-tham-gia", "/api/nguoi-dung/vai-tro", "/api/nguoi-thue")) {
            MockHttpServletResponse r = goi("GET", url, null, token);
            // H12 (S1): danh sách của QTHT trả rỗng 200 thay vì 403; điều bắt buộc là không có dữ liệu của tổ chức nào
            assertThat(r.getStatus()).as(url).isIn(200, 400, 403, 404);
            assertThat(r.getContentAsString()).as(url).doesNotContain("MARKER");
        }
        assertThat(goi("GET", "/api/nguoi-dung/vai-tro", null, chu()).getContentAsString()).contains("QUAN_LY").doesNotContain("QTHT");
    }
}
