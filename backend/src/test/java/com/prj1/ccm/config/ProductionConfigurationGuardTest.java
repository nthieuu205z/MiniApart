package com.prj1.ccm.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.env.MockEnvironment;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductionConfigurationGuardTest {
    private static final String KHOA = "khoa-rieng-" + "x".repeat(40);

    private void chay(MockEnvironment env) { chay(env, 0L); }

    private void chay(MockEnvironment env, long taiKhoanMau) {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        when(jdbc.queryForObject(contains("rolsuper"), eq(Boolean.class))).thenReturn(false);
        when(jdbc.queryForObject(contains("TAI_KHOAN"), eq(Long.class))).thenReturn(taiKhoanMau);
        new ProductionConfigurationGuard(env, jdbc).run(new DefaultApplicationArguments());
    }

    private MockEnvironment prodHopLe() {
        MockEnvironment env = new MockEnvironment().withProperty("app.auth.jwt-secret", KHOA).withProperty("app.anh.link-secret", KHOA)
                .withProperty("app.email.provider", "brevo").withProperty("app.email.api-key", "khoa-email")
                .withProperty("app.lien-ket.public-url", "https://ardo.example.vn");
        env.setActiveProfiles("prod");
        return env;
    }

    @Test
    void prodHopLe_chay() {
        assertThatCode(() -> chay(prodHopLe())).doesNotThrowAnyException();
    }

    @Test
    void prodTuChoiEmailProviderLog() {
        MockEnvironment env = prodHopLe().withProperty("app.email.provider", "log");
        assertThatThrownBy(() -> chay(env)).hasMessageContaining("ARDO_EMAIL_PROVIDER=log");
    }

    @Test
    void prodTuChoiThieuApiKey_vaPublicUrlKhongHttps() {
        assertThatThrownBy(() -> chay(prodHopLe().withProperty("app.email.api-key", " "))).hasMessageContaining("ARDO_EMAIL_API_KEY");
        assertThatThrownBy(() -> chay(prodHopLe().withProperty("app.lien-ket.public-url", "http://ardo.example.vn"))).hasMessageContaining("https");
    }

    @Test
    void prodTuChoiTaiKhoanMauV2HoatDong() {
        assertThatThrownBy(() -> chay(prodHopLe(), 2)).hasMessageContaining("tài khoản mẫu V2");
    }

    @Test
    void prodChoPhepEmailLogTamKhiCoCoRoRang() {
        MockEnvironment env = prodHopLe().withProperty("app.email.provider", "log").withProperty("app.email.api-key", "")
                .withProperty("app.email.cho-phep-log", "true");
        assertThatCode(() -> chay(env)).doesNotThrowAnyException();
    }

    @Test
    void khongPhaiProd_khongKiemTra() {
        MockEnvironment env = new MockEnvironment().withProperty("app.email.provider", "log");
        assertThatCode(() -> chay(env)).doesNotThrowAnyException();
    }
}
