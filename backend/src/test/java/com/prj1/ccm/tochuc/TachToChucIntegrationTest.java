package com.prj1.ccm.tochuc;

import com.prj1.ccm.auth.JwtTokenService;
import com.prj1.ccm.auth.NguoiDungRepository;
import com.prj1.ccm.support.EndpointDanhMuc;
import com.prj1.ccm.support.HaiToChucFixture;
import com.prj1.ccm.support.HaiToChucFixture.ToChuc;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Quét mọi endpoint nghiệp vụ (tach-to-chuc/endpoints.txt) bằng 8 danh tính của tổ chức này trên id của tổ chức kia,
 * cả hai chiều (spec §5.4). Giới hạn đã biết: thân POST/PUT là {} nên nhiều endpoint ghi dừng ở 400 (validate) trước
 * tầng quyền; id của tài sản, ảnh, thanh toán, báo giá, cảnh báo, lịch hẹn… chưa có fixture nên là id không tồn tại
 * (404 tầm thường) - H-test riêng bù từng chỗ.
 */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class TachToChucIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new com.prj1.ccm.support.TestPostgres("postgres:17-alpine");
    private static final Pattern BIEN = Pattern.compile("\\{([A-Za-z]+)}");
    private static final long KHONG_CO = 987_654_321L;

    @Autowired MockMvc mockMvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired NguoiDungRepository thanhVienRepo;

    @DynamicPropertySource
    static void ds(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void khongDanhTinhNaoCuaToChucNayChamDuocDuLieuToChucKia_haiChieu() throws Exception {
        HaiToChucFixture f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo);
        List<String> endpoints = EndpointDanhMuc.nghiepVu();
        Map<String, String> truoc = checksum();
        int soRequest = 0, soHai = 0, soNgoaiLe = 0;
        List<String> loi = new ArrayList<>();
        for (ToChuc[] cap : new ToChuc[][]{{f.a, f.b}, {f.b, f.a}}) {
            ToChuc nan = cap[0], tanCong = cap[1];
            Map<String, String> danhTinh = f.danhTinh(tanCong);
            assertThat(danhTinh).hasSize(8);
            for (String e : endpoints) {
                String[] p = e.split(" ", 2);
                String url = thayBien(p[1], nan);
                boolean coId = !url.equals(p[1]);
                for (var dt : danhTinh.entrySet()) {
                    var rb = request(HttpMethod.valueOf(p[0]), url).header("Authorization", "Bearer " + dt.getValue());
                    if (!p[0].equals("GET") && !p[0].equals("DELETE")) rb = rb.contentType(MediaType.APPLICATION_JSON).content("{}");
                    soRequest++;
                    org.springframework.mock.web.MockHttpServletResponse res;
                    try {
                        res = mockMvc.perform(rb).andReturn().getResponse();
                    } catch (Exception ex) { // vd endpoint multipart nhận thân JSON: bị từ chối, không có phản hồi 2xx
                        soNgoaiLe++;
                        continue;
                    }
                    String ghi = tanCong.nhan() + "->" + nan.nhan() + " " + dt.getKey() + " " + e + " = " + res.getStatus();
                    if (coId && res.getStatus() / 100 == 2) { soHai++; loi.add("2xx tren id kia: " + ghi); }
                    if (res.getContentAsString().contains(nan.marker())) loi.add("lo marker: " + ghi);
                }
            }
        }
        System.out.println("TACH_TO_CHUC: " + soRequest + " request, " + endpoints.size() + " handler x 8 danh tinh x 2 chieu, "
                + soHai + " phan hoi 2xx tren id to chuc kia, " + soNgoaiLe + " bi tu choi bang ngoai le (multipart)");
        assertThat(soRequest).isEqualTo(endpoints.size() * 8 * 2);
        assertThat(loi).as("vi pham tach to chuc").isEmpty();
        assertThat(checksum()).as("du lieu khong doi sau luot quet").isEqualTo(truoc);
    }

    /** Chống chặn nhầm: cùng tổ chức, CHU/QL có quyền toà vẫn 2xx; QL không có quyền toà vẫn 403 (không phải 404). */
    @Test
    void cungToChuc_vanChayDuoc_vaThieuQuyenToaVan403() throws Exception {
        HaiToChucFixture f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo);
        int hai = 0;
        boolean thayMarker = false;
        for (ToChuc t : new ToChuc[]{f.a, f.b}) {
            String chu = f.token(t.thanhVien().get("CHU") != null ? t.thanhVien().get("CHU") : t.thanhVien().get("M4"));
            for (String e : EndpointDanhMuc.nghiepVu()) {
                if (!e.startsWith("GET ")) continue;
                var res = mockMvc.perform(get(thayBien(e.substring(4), t)).header("Authorization", "Bearer " + chu)).andReturn().getResponse();
                if (res.getStatus() / 100 == 2) {
                    hai++;
                    thayMarker |= res.getContentAsString().contains(t.marker());
                }
            }
            String toaPccc = "/api/toa-nha/" + t.toaNhaId() + "/pccc";
            assertThat(mockMvc.perform(get(toaPccc).header("Authorization", "Bearer " + f.token(t.thanhVien().get("QL")))).andReturn().getResponse().getStatus())
                    .as("QL co quyen toa").isEqualTo(200);
            long qlKhongQuyen = com.prj1.ccm.support.TaiKhoanThu.tao(jdbc, "QUAN_LY", t.id());
            assertThat(mockMvc.perform(get(toaPccc).header("Authorization", "Bearer " + f.token(qlKhongQuyen))).andReturn().getResponse().getStatus())
                    .as("QL cung to chuc khong co quyen toa").isEqualTo(403);
            ToChuc kia = t == f.a ? f.b : f.a;
            assertThat(mockMvc.perform(get(toaPccc).header("Authorization", "Bearer " + f.token(kia.thanhVien().get("QL")))).andReturn().getResponse().getStatus())
                    .as("QL to chuc khac").isEqualTo(404);
        }
        System.out.println("CUNG_TO_CHUC: " + hai + " GET 2xx");
        assertThat(hai).as("GET cung to chuc 2xx").isGreaterThanOrEqualTo(30);
        assertThat(thayMarker).isTrue();
    }

    /** Spec §2 (S2): token chưa chọn tổ chức - mọi handler nghiệp vụ 403 CHUA_CHON_TO_CHUC; nhóm mức tài khoản không bị chặn nhầm. */
    @Test
    void tokenKhongThanhVien_moiHandlerNghiepVu403ChuaChonToChuc_nhomTaiKhoanKhongBiChan() throws Exception {
        HaiToChucFixture f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo);
        long taiKhoan = com.prj1.ccm.support.TaiKhoanThu.taoTaiKhoan(jdbc, "Khong to chuc", "0955" + System.nanoTime() % 1_000_000, "x");
        String token = tokens.createTokenTaiKhoan(taiKhoan, 0);
        int soKiemTra = 0, ngoaiLe = 0;
        List<String> loi = new ArrayList<>();
        for (String e : EndpointDanhMuc.nghiepVu()) {
            String[] p = e.split(" ", 2);
            var rb = request(HttpMethod.valueOf(p[0]), thayBien(p[1], f.a)).header("Authorization", "Bearer " + token);
            if (!p[0].equals("GET") && !p[0].equals("DELETE")) rb = rb.contentType(MediaType.APPLICATION_JSON).content("{}");
            org.springframework.mock.web.MockHttpServletResponse res;
            try {
                res = mockMvc.perform(rb).andReturn().getResponse();
            } catch (Exception ex) { // multipart nhận thân JSON: bị từ chối trước handler
                ngoaiLe++;
                continue;
            }
            soKiemTra++;
            if (res.getStatus() == 415) { ngoaiLe++; continue; }
            if (res.getStatus() != 403 || !res.getContentAsString().contains("CHUA_CHON_TO_CHUC")) loi.add(e + " = " + res.getStatus());
        }
        System.out.println("KHONG_TO_CHUC: " + soKiemTra + " handler duoc kiem, " + ngoaiLe + " bi tu choi truoc handler (multipart/415)");
        assertThat(loi).as("handler nghiep vu khong chan token chua chon to chuc").isEmpty();
        assertThat(soKiemTra - ngoaiLe).isGreaterThan(EndpointDanhMuc.nghiepVu().size() - 15);
        for (String e : EndpointDanhMuc.taiKhoan()) {
            String[] p = e.split(" ", 2);
            var rb = request(HttpMethod.valueOf(p[0]), p[1].replaceAll("\\{[^}]+}", "1")).header("Authorization", "Bearer " + token);
            if (!p[0].equals("GET")) rb = rb.contentType(MediaType.APPLICATION_JSON).content("{}");
            int st = mockMvc.perform(rb).andReturn().getResponse().getStatus();
            assertThat(st).as(e).isNotIn(401, 403);
        }
    }

    private String thayBien(String mau, ToChuc t) {
        Matcher m = BIEN.matcher(mau);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            String truocBien = mau.substring(0, m.start());
            String doan = truocBien.substring(truocBien.lastIndexOf('/', truocBien.length() - 2) + 1).replace("/", "");
            m.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf(giaTri(m.group(1), doan, t))));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private Object giaTri(String ten, String doanTruoc, ToChuc t) {
        return switch (ten) {
            case "toaNhaId" -> t.toaNhaId();
            case "phongId" -> t.phongId();
            case "dichVuId" -> t.dichVuId();
            case "kyId" -> t.kyId();
            case "nguoiThueId" -> t.nguoiThueId();
            case "hopDongId" -> t.hopDongId();
            case "hoaDonId" -> t.hoaDonId();
            case "yeuCauId" -> t.yeuCauId();
            case "nguoiDungId" -> t.thanhVien().get("THO");
            case "thongBaoThamChieu" -> t.maThongBao();
            case "id" -> switch (doanTruoc) {
                case "toa-nha" -> t.toaNhaId();
                case "yeu-cau-sua-chua", "cong-viec" -> t.yeuCauId();
                case "thong-bao" -> t.thongBaoId();
                case "nguoi-dung" -> t.thanhVien().get("THO");
                default -> KHONG_CO;
            };
            default -> KHONG_CO;
        };
    }

    /** Băm từng bảng (trừ nhật ký, tài khoản/thành viên có bộ đếm phiên). */
    private Map<String, String> checksum() {
        Map<String, String> r = new java.util.TreeMap<>();
        for (String bang : jdbc.queryForList("SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE' "
                + "AND table_name NOT IN ('flyway_schema_history','nhat_ky_thao_tac','tai_khoan','nguoi_dung','lan_dang_nhap_sai','theo_doi_dang_nhap') ORDER BY 1", String.class)) {
            r.put(bang, jdbc.queryForObject("SELECT COALESCE(md5(string_agg(x::text, '|' ORDER BY x::text)), '') || ':' || count(*) FROM " + bang + " x", String.class));
        }
        return r;
    }
}
