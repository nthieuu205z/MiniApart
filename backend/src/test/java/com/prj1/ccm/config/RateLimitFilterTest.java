package com.prj1.ccm.config;

import com.prj1.ccm.auth.AuthErrorWriter;
import com.prj1.ccm.auth.JwtTokenService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitFilterTest {
    private final ObjectMapper json = JsonMapper.builder().build();
    private final TurnstileVerifier turnstile = mock(TurnstileVerifier.class);
    private final long[] now = {1_000_000L};
    private final Clock clock = new Clock() {
        @Override public java.time.ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId z) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(now[0]); }
        @Override public long millis() { return now[0]; }
    };
    private final RateLimitFilter filter = new RateLimitFilter(json, mock(JwtTokenService.class), new AuthErrorWriter(json), turnstile, clock, true);

    private MockHttpServletResponse goi(String body, String ip, FilterChain chain) throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/api/auth/dang-ky");
        req.setRemoteAddr(ip);
        req.setContent(body.getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse res = new MockHttpServletResponse();
        filter.doFilter(req, res, chain);
        return res;
    }

    @Test
    void xoHoiDanTheoThoiGian_vaThanRequestVanDocDuocSauKhiLoc() throws Exception {
        String[] doc = new String[1];
        FilterChain chain = (rq, rs) -> doc[0] = new String(rq.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        for (int i = 0; i < 5; i++) assertThat(goi("{\"email\":\"a" + i + "@x.vn\"}", "203.0.113.1", chain).getStatus()).isEqualTo(200);
        assertThat(doc[0]).isEqualTo("{\"email\":\"a4@x.vn\"}");
        MockHttpServletResponse bi = goi("{\"email\":\"a9@x.vn\"}", "203.0.113.1", chain);
        assertThat(bi.getStatus()).isEqualTo(429);
        assertThat(Long.parseLong(bi.getHeader("Retry-After"))).isBetween(1L, 720L); // 5 lượt/giờ: 12 phút một lượt
        now[0] += Duration.ofMinutes(13).toMillis();
        assertThat(goi("{\"email\":\"a10@x.vn\"}", "203.0.113.1", chain).getStatus()).isEqualTo(200);
    }

    @Test
    void luotBiTuChoiKhongTruLuotCuaLuatKhac() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        for (int i = 0; i < 3; i++) goi("{\"email\":\"cung@x.vn\"}", "203.0.113." + (10 + i), chain); // hết 3 lượt email
        for (int i = 0; i < 10; i++) assertThat(goi("{\"email\":\"cung@x.vn\"}", "203.0.113.50", chain).getStatus()).isEqualTo(429);
        // IP 203.0.113.50 chưa bị trừ lượt nào: 5 email khác vẫn qua hết
        for (int i = 0; i < 5; i++) assertThat(goi("{\"email\":\"khac" + i + "@x.vn\"}", "203.0.113.50", chain).getStatus()).isEqualTo(200);
    }

    @Test
    void captcha_batThiPhaiDat_tatThiBoQua() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        when(turnstile.bat()).thenReturn(true);
        when(turnstile.hopLe(any(), any())).thenReturn(false);
        when(turnstile.hopLe("ok", "203.0.113.2")).thenReturn(true);
        assertThat(goi("{\"email\":\"c1@x.vn\"}", "203.0.113.2", chain).getStatus()).isEqualTo(400);
        assertThat(goi("{\"email\":\"c2@x.vn\",\"captcha\":\"ok\"}", "203.0.113.2", chain).getStatus()).isEqualTo(200);
        verify(chain, times(1)).doFilter(any(), any());
        when(turnstile.bat()).thenReturn(false);
        assertThat(goi("{\"email\":\"c3@x.vn\"}", "203.0.113.2", chain).getStatus()).isEqualTo(200);
        verify(chain, never()).doFilter(any(), org.mockito.ArgumentMatchers.isNull());
    }

    @Test
    void diaChiIp_tinXffChiKhiTuProxyNoiBo_layBenPhaiNhatLaDiaChiCongCong() {
        MockHttpServletRequest r = new MockHttpServletRequest();
        r.setRemoteAddr("172.18.0.5");
        r.addHeader("X-Forwarded-For", "6.6.6.6, 203.0.113.9, 10.0.0.2");
        assertThat(RateLimitFilter.diaChiIp(r)).isEqualTo("203.0.113.9");
        MockHttpServletRequest ngoai = new MockHttpServletRequest();
        ngoai.setRemoteAddr("198.51.100.7");
        ngoai.addHeader("X-Forwarded-For", "6.6.6.6");
        assertThat(RateLimitFilter.diaChiIp(ngoai)).isEqualTo("198.51.100.7");
        MockHttpServletRequest rac = new MockHttpServletRequest();
        rac.setRemoteAddr("127.0.0.1");
        rac.addHeader("X-Forwarded-For", "evil.example.com");
        assertThat(RateLimitFilter.diaChiIp(rac)).isEqualTo("evil.example.com"); // không phân giải tên miền; vẫn chỉ là khoá, không gây DNS
    }
}
