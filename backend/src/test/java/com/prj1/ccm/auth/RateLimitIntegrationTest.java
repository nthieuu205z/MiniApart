package com.prj1.ccm.auth;

import com.prj1.ccm.config.RateLimitFilter;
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

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Rate limit bật thật (mặc định test tắt): 429 + Retry-After ở các nhóm route của S2. */
@Testcontainers
@SpringBootTest(properties = {"app.nhac-tien.enabled=false", "app.rate-limit.enabled=true"})
@AutoConfigureMockMvc
class RateLimitIntegrationTest {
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
    @Autowired JwtTokenService tokens;
    @Autowired RateLimitFilter filter;
    @Autowired com.prj1.ccm.auth.NguoiDungRepository thanhVienRepo;

    private static String mail() {
        return "rl" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
    }

    /** ip = địa chỉ khách; request đến từ proxy nội bộ (127.0.0.1) nên X-Forwarded-For được tin. */
    private ResultActions goi(String url, String body, String ip, String token) throws Exception {
        var rb = post(url).contentType(MediaType.APPLICATION_JSON).content(body).header("X-Forwarded-For", ip);
        if (token != null) rb = rb.header("Authorization", "Bearer " + token);
        return mvc.perform(rb);
    }

    private String dangKy(String email) {
        return "{\"hoTen\":\"Thu\",\"email\":\"" + email + "\"}";
    }

    @Test
    void dangKy_lanThu6CungIp429_ipKhacVanQua() throws Exception {
        for (int i = 0; i < 5; i++) goi("/api/auth/dang-ky", dangKy(mail()), "203.0.113.10", null).andExpect(status().isAccepted());
        goi("/api/auth/dang-ky", dangKy(mail()), "203.0.113.10", null).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        goi("/api/auth/dang-ky", dangKy(mail()), "203.0.113.11", null).andExpect(status().isAccepted());
    }

    @Test
    void dangKy_lanThu4CungEmail429_duIpKhacNhau() throws Exception {
        String m = mail();
        for (int i = 0; i < 3; i++) goi("/api/auth/dang-ky", dangKy(m), "203.0.113." + (20 + i), null).andExpect(status().isAccepted());
        goi("/api/auth/dang-ky", dangKy(m.toUpperCase()), "203.0.113.30", null).andExpect(status().isTooManyRequests());
    }

    @Test
    void ipGiaMaoTuNguonNgoaiBiBoQua() throws Exception {
        for (int i = 0; i < 6; i++) {
            final int lan = i;
            var res = mvc.perform(post("/api/auth/dang-ky").contentType(MediaType.APPLICATION_JSON).content(dangKy(mail()))
                    .header("X-Forwarded-For", "203.0.113." + (40 + lan)).with(r -> {
                        r.setRemoteAddr("198.51.100.7"); // không phải proxy nội bộ
                        return r;
                    }));
            res.andExpect(i < 5 ? status().isAccepted() : status().isTooManyRequests());
        }
    }

    @Test
    void quenMatKhau_cachNhauToiThieu60Giay_vaBaLanMoiGio() throws Exception {
        String m = mail();
        goi("/api/auth/quen-mat-khau", "{\"email\":\"" + m + "\"}", "203.0.113.50", null).andExpect(status().isAccepted());
        goi("/api/auth/quen-mat-khau", "{\"email\":\"" + m + "\"}", "203.0.113.51", null).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        goi("/api/auth/quen-mat-khau", "{\"email\":\"" + mail() + "\"}", "203.0.113.52", null).andExpect(status().isAccepted());
    }

    @Test
    void login_lanThu21CungIp429() throws Exception {
        for (int i = 0; i < 20; i++) {
            goi("/api/auth/login", "{\"dinhDanh\":\"khong@co.vn\",\"matKhau\":\"x\"}", "203.0.113.60", null).andExpect(status().isUnauthorized());
        }
        goi("/api/auth/login", "{\"dinhDanh\":\"khong@co.vn\",\"matKhau\":\"x\"}", "203.0.113.60", null).andExpect(status().isTooManyRequests());
    }

    @Test
    void xemMaXacThuc_lanThu31CungIp429() throws Exception {
        for (int i = 0; i < 30; i++) goi("/api/auth/xac-thuc-email/xem", "{\"ma\":\"x\"}", "203.0.113.70", null).andExpect(status().isBadRequest());
        goi("/api/auth/xac-thuc-email/xem", "{\"ma\":\"x\"}", "203.0.113.70", null).andExpect(status().isTooManyRequests());
    }

    @Test
    void taoToChuc_lanThu4TrongGioTheoTaiKhoan429_taiKhoanKhacVanQua() throws Exception {
        String a = tokens.createTokenTaiKhoan(TaiKhoanThu.taoTaiKhoan(jdbc, "A", "0966" + System.nanoTime() % 1_000_000, "x"), 0);
        String b = tokens.createTokenTaiKhoan(TaiKhoanThu.taoTaiKhoan(jdbc, "B", "0955" + System.nanoTime() % 1_000_000, "x"), 0);
        for (int i = 0; i < 3; i++) goi("/api/to-chuc", "{\"ten\":\"To chuc " + i + "\"}", "203.0.113.80", a).andExpect(status().isOk());
        goi("/api/to-chuc", "{\"ten\":\"To chuc 4\"}", "203.0.113.81", a).andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
        goi("/api/to-chuc", "{\"ten\":\"To chuc B\"}", "203.0.113.80", b).andExpect(status().isOk());
    }

    @Test
    void datLichHen_lanThu11TrongGioCungIp429_ipKhacVanQua() throws Exception {
        for (int i = 0; i < 10; i++) {
            int st = goi("/api/public/dat-lich-hen", "{}", "203.0.113.130", null).andReturn().getResponse().getStatus();
            assertThat(st).as("lần " + (i + 1)).isNotEqualTo(429);
        }
        goi("/api/public/dat-lich-hen", "{}", "203.0.113.130", null).andExpect(status().isTooManyRequests()).andExpect(header().exists("Retry-After"));
        assertThat(goi("/api/public/dat-lich-hen", "{}", "203.0.113.131", null).andReturn().getResponse().getStatus()).isNotEqualTo(429);
    }

    @Test
    void thamGia_lanThu31CungIp429() throws Exception {
        for (int i = 0; i < 30; i++) goi("/api/tham-gia/xem", "{\"ma\":\"x\"}", "203.0.113.100", null).andExpect(status().isUnauthorized());
        goi("/api/tham-gia/xem", "{\"ma\":\"x\"}", "203.0.113.100", null).andExpect(status().isTooManyRequests());
        goi("/api/tham-gia", "{\"ma\":\"x\"}", "203.0.113.100", null).andExpect(status().isTooManyRequests()); // cùng nhóm tham-gia/**
        goi("/api/tham-gia", "{\"ma\":\"x\"}", "203.0.113.101", null).andExpect(status().isUnauthorized());
    }

    @Test
    void thanhVienMoi_lanThu31CungToChuc429_toChucKhacVanQua() throws Exception {
        long a = jdbc.queryForObject("INSERT INTO TO_CHUC(ma, ten, trang_thai) VALUES (?, 'RL A', 'HOAT_DONG') RETURNING id", Long.class, "rl-" + UUID.randomUUID());
        long b = jdbc.queryForObject("INSERT INTO TO_CHUC(ma, ten, trang_thai) VALUES (?, 'RL B', 'HOAT_DONG') RETURNING id", Long.class, "rl-" + UUID.randomUUID());
        String chuA = tokens.createToken(thanhVienRepo.findThanhVienChoXacThuc(TaiKhoanThu.tao(jdbc, "CHU", a)).orElseThrow());
        String chuB = tokens.createToken(thanhVienRepo.findThanhVienChoXacThuc(TaiKhoanThu.tao(jdbc, "CHU", b)).orElseThrow());
        for (int i = 0; i < 30; i++) goi("/api/thanh-vien/moi", "{}", "203.0.113." + (110 + i % 5), chuA).andExpect(status().isBadRequest());
        goi("/api/thanh-vien/moi", "{}", "203.0.113.120", chuA).andExpect(status().isTooManyRequests());
        goi("/api/thanh-vien/moi", "{}", "203.0.113.110", chuB).andExpect(status().isBadRequest());
    }

    @Test
    void nhomMoiDangKyBangHamDungChung_loiQuaSoLan429() throws Exception {
        filter.dangKyNhom("thu-nghiem", "POST", "/api/public/nhom-thu-nghiem", RateLimitFilter.Luat.moi(RateLimitFilter.Khoa.IP, 2, Duration.ofHours(1)));
        for (int i = 0; i < 2; i++) goi("/api/public/nhom-thu-nghiem", "{}", "203.0.113.90", null).andExpect(status().isNotFound());
        goi("/api/public/nhom-thu-nghiem", "{}", "203.0.113.90", null).andExpect(status().isTooManyRequests());
        assertThat(true).isTrue();
    }
}
