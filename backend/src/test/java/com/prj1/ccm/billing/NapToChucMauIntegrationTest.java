package com.prj1.ccm.billing;

import com.prj1.ccm.config.KhoiTaoProd;
import com.prj1.ccm.config.ProductionConfigurationGuard;
import com.prj1.ccm.support.TestPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Nạp tổ chức mẫu lúc khởi động trên DB ĐÃ có một tổ chức thật (trùng cả mã toà DEMO-P1): dữ liệu cũ phải nguyên, chạy lại không trùng. */
@Testcontainers
@AutoConfigureMockMvc
@SpringBootTest(properties = {"app.nhac-tien.enabled=false", "ardo.nap-to-chuc-mau=true", "ardo.mau.mat-khau=MatKhauMauTest2026"})
class NapToChucMauIntegrationTest {
    @Container
    static final TestPostgres POSTGRES = new TestPostgres("postgres:17-alpine");
    static final List<String> BANG_THAT = List.of("TO_CHUC", "TAI_KHOAN", "NGUOI_DUNG", "TOA_NHA", "PHONG");
    static String truoc;

    @DynamicPropertySource
    static void ds(DynamicPropertyRegistry r) {
        // Dựng "prod đã có dữ liệu thật" TRƯỚC khi Spring (và seeder) khởi động.
        var db = new DriverManagerDataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
        org.flywaydb.core.Flyway.configure().dataSource(db).load().migrate();
        var j = new JdbcTemplate(db);
        Long org = j.queryForObject("INSERT INTO TO_CHUC(ma,ten,trang_thai) VALUES ('that','Tổ chức thật','HOAT_DONG') RETURNING id", Long.class);
        Long tk = j.queryForObject("INSERT INTO TAI_KHOAN(ho_ten,email,so_dien_thoai,mat_khau_hash,trang_thai) VALUES ('Chủ thật','that@example.invalid','0912345678','x','HOAT_DONG') RETURNING id", Long.class);
        j.update("INSERT INTO NGUOI_DUNG(tai_khoan_id,to_chuc_id,ho_ten,so_dien_thoai,vai_tro,trang_thai) VALUES (?,?,'Chủ thật','0912345678','CHU','HOAT_DONG')", tk, org);
        Long toa = j.queryForObject("INSERT INTO TOA_NHA(to_chuc_id,ma_toa,ten,dia_chi,so_tang,ngay_chot_so,so_ngay_han_tt,tk_ngan_hang,nguong_that_thoat,ma_ngan_hang) VALUES (?,'DEMO-P1','Toà thật','x',3,25,7,'1',0,'970422') RETURNING id", Long.class, org);
        j.update("INSERT INTO PHONG(toa_nha_id,so_phong,tang,dien_tich,suc_chua,gia_thue_mac_dinh,loai_phong,trang_thai) VALUES (?,'101',1,20,2,2000000,'Studio','TRONG')", toa);
        truoc = chuKy(j, org);
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    static String chuKy(JdbcTemplate j, Long org) {
        return j.queryForObject("""
                SELECT md5(concat_ws('|',
                  (SELECT string_agg(t::text,',' ORDER BY id) FROM TO_CHUC t WHERE id=?1),
                  (SELECT string_agg(t::text,',' ORDER BY id) FROM NGUOI_DUNG t WHERE to_chuc_id=?1),
                  (SELECT string_agg(t::text,',' ORDER BY id) FROM TAI_KHOAN t WHERE email='that@example.invalid'),
                  (SELECT string_agg(t::text,',' ORDER BY id) FROM TOA_NHA t WHERE to_chuc_id=?1),
                  (SELECT string_agg(p::text,',' ORDER BY p.id) FROM PHONG p JOIN TOA_NHA t ON t.id=p.toa_nha_id WHERE t.to_chuc_id=?1)))
                """.replace("?1", String.valueOf(org)), String.class);
    }

    @Autowired JdbcTemplate jdbc;
    @Autowired PresentationDemoSeeder seeder;
    @Autowired MockMvc mvc;

    private long dem(String sql) { return jdbc.queryForObject(sql, Long.class); }
    private Long orgThat() { return jdbc.queryForObject("SELECT id FROM TO_CHUC WHERE ma='that'", Long.class); }
    private Long orgMau() { return jdbc.queryForObject("SELECT id FROM TO_CHUC WHERE ma='mau-lumor'", Long.class); }

    @Test
    void napVaoToChucMoiKhongDungDuLieuCuVaKhongTaoQtht() {
        Long mau = orgMau();
        assertThat(truoc).isEqualTo(chuKy(jdbc, orgThat()));
        assertThat(dem("SELECT count(*) FROM TOA_NHA WHERE to_chuc_id=" + mau)).isEqualTo(6);
        assertThat(dem("SELECT count(*) FROM PHONG p JOIN TOA_NHA t ON t.id=p.toa_nha_id WHERE t.to_chuc_id=" + mau)).isEqualTo(72);
        assertThat(dem("SELECT count(*) FROM HOA_DON WHERE to_chuc_id=" + mau)).isPositive();
        assertThat(dem("SELECT count(*) FROM TAI_KHOAN WHERE so_dien_thoai='0999000001'")).as("không có QTHT mẫu").isZero();
        assertThat(dem("SELECT count(*) FROM NGUOI_DUNG WHERE vai_tro='QTHT' AND so_dien_thoai LIKE '0999%'")).isZero();
        assertThat(dem("SELECT count(*) FROM NGUOI_DUNG WHERE so_dien_thoai LIKE '099900%' AND to_chuc_id<>" + mau)).isZero();
        // ngày mốc = hôm nay (VN): kỳ đang mở của toà mẫu là tháng hiện tại
        assertThat(dem("SELECT count(*) FROM KY_THANH_TOAN k JOIN TOA_NHA t ON t.id=k.toa_nha_id WHERE t.to_chuc_id=" + mau
                + " AND k.trang_thai='DANG_MO' AND k.thang=EXTRACT(MONTH FROM (now() AT TIME ZONE 'Asia/Ho_Chi_Minh'))")).isEqualTo(6);
    }

    @Test
    void chayLaiKhongTrungVaKhongDoiGi() {
        long[] a = {dem("SELECT count(*) FROM TO_CHUC"), dem("SELECT count(*) FROM TAI_KHOAN"), dem("SELECT count(*) FROM TOA_NHA"),
                dem("SELECT count(*) FROM HOA_DON"), dem("SELECT count(*) FROM NHAT_KY_THAO_TAC")};
        seeder.run();
        long[] b = {dem("SELECT count(*) FROM TO_CHUC"), dem("SELECT count(*) FROM TAI_KHOAN"), dem("SELECT count(*) FROM TOA_NHA"),
                dem("SELECT count(*) FROM HOA_DON"), dem("SELECT count(*) FROM NHAT_KY_THAO_TAC")};
        assertThat(b).isEqualTo(a);
    }

    @Test
    void chuMauDangNhapChiThayToChucMau() throws Exception {
        var m = new ObjectMapper();
        String token = m.readTree(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(m.writeValueAsString(Map.of("soDienThoai", "0999000011", "matKhau", "MatKhauMauTest2026"))))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).path("token").asText();
        var toa = m.readTree(mvc.perform(get("/api/toa-nha").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        assertThat(toa.size()).as("Chủ 0999000011 chỉ được gán 3 trong 6 toà").isEqualTo(3);
        var tt = mvc.perform(get("/api/thanh-vien").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(tt).doesNotContain("Chủ thật").doesNotContain("0912345678");
        String chung = mvc.perform(get("/api/public/toa-nha")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        assertThat(chung).contains("An Nhiên Residence");
    }

    @Test
    void khoiTaoProdVaGuardKhongDungToChucMau() {
        long truocTk = dem("SELECT count(*) FROM TAI_KHOAN"), truocToa = dem("SELECT count(*) FROM TOA_NHA");
        var prod = new MockEnvironment().withProperty("spring.profiles.active", "prod");
        prod.setActiveProfiles("prod");
        new KhoiTaoProd(prod, jdbc).run(new DefaultApplicationArguments());
        assertThat(dem("SELECT count(*) FROM TAI_KHOAN")).isEqualTo(truocTk);
        assertThat(dem("SELECT count(*) FROM TOA_NHA")).isEqualTo(truocToa);
        assertThat(orgMau()).isNotNull();

        prod.setProperty("app.auth.jwt-secret", "k".repeat(40));
        prod.setProperty("app.anh.link-secret", "k".repeat(40));
        prod.setProperty("app.email.provider", "resend");
        prod.setProperty("app.email.api-key", "x");
        prod.setProperty("app.lien-ket.public-url", "https://example.invalid");
        var guard = new ProductionConfigurationGuard(prod, jdbc);
        // tài khoản V2 cũ (090…) còn hoạt động vẫn bị chặn…
        assertThatThrownBy(() -> guard.run(new DefaultApplicationArguments())).hasMessageContaining("tài khoản mẫu V2");
        // …còn tài khoản tổ chức mẫu (0999…) thì không bị coi là V2
        jdbc.update("UPDATE TAI_KHOAN SET trang_thai='BI_KHOA' WHERE so_dien_thoai LIKE '09000000%'");
        try { guard.run(new DefaultApplicationArguments()); }
        catch (IllegalStateException e) { assertThat(e.getMessage()).doesNotContain("tài khoản mẫu V2"); }
    }
}
