package com.prj1.ccm.email;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmailAdaptersTest {
    private final ObjectMapper json = JsonMapper.builder().build();
    private final ThuGiaoDich thu = new ThuGiaoDich("a@x.vn", "Tiêu đề", "<p>html</p>", "text http://l/x#ma=abc");
    private HttpServer server;
    private final AtomicReference<String> body = new AtomicReference<>();
    private final AtomicReference<com.sun.net.httpserver.Headers> headers = new AtomicReference<>();

    private URI chay(int ma) throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            body.set(new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            headers.set(ex.getRequestHeaders());
            ex.sendResponseHeaders(ma, -1);
            ex.close();
        });
        server.start();
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
    }

    @AfterEach
    void dung() {
        if (server != null) server.stop(0);
    }

    @Test
    void brevo_headerApiKey_vaThanDungMau() throws Exception {
        new BrevoEmail(chay(201), "khoa-brevo", "Lumor <no-reply@ardo.vn>", json).gui(thu);
        JsonNode b = json.readTree(body.get());
        assertThat(headers.get().getFirst("api-key")).isEqualTo("khoa-brevo");
        assertThat(b.path("sender").path("email").asString()).isEqualTo("no-reply@ardo.vn");
        assertThat(b.path("sender").path("name").asString()).isEqualTo("Lumor");
        assertThat(b.path("to").get(0).path("email").asString()).isEqualTo("a@x.vn");
        assertThat(b.path("subject").asString()).isEqualTo("Tiêu đề");
        assertThat(b.path("htmlContent").asString()).isEqualTo("<p>html</p>");
        assertThat(b.path("textContent").asString()).startsWith("text");
    }

    @Test
    void resend_bearer_vaThanDungMau() throws Exception {
        new ResendEmail(chay(200), "khoa-resend", "Lumor <no-reply@ardo.vn>", json).gui(thu);
        JsonNode b = json.readTree(body.get());
        assertThat(headers.get().getFirst("Authorization")).isEqualTo("Bearer khoa-resend");
        assertThat(b.path("from").asString()).isEqualTo("Lumor <no-reply@ardo.vn>");
        assertThat(b.path("to").get(0).asString()).isEqualTo("a@x.vn");
        assertThat(b.path("html").asString()).isEqualTo("<p>html</p>");
    }

    @Test
    void nhaCungCapTraLoi_baoLoiKhongKemNoiDungThu() throws Exception {
        BrevoEmail loi = new BrevoEmail(chay(401), "k", "Lumor <a@b.vn>", json);
        assertThatThrownBy(() -> loi.gui(thu)).isInstanceOf(IllegalStateException.class).hasMessageContaining("401")
                .message().doesNotContain("abc");
    }

    @Test
    void hopThuDev_giu20ThuGanNhat_vaLogLinkOnlyTrongBoNho() {
        HopThuDev hop = new HopThuDev();
        for (int i = 0; i < 25; i++) hop.gui(new ThuGiaoDich("n" + i + "@x.vn", "t", "h", "xem http://l/x#ma=m" + i));
        assertThat(hop.thuGanNhat()).hasSize(20);
        assertThat(hop.thuCuoiCho("N24@x.vn")).isNotNull();
        assertThat(hop.thuCuoiCho("n0@x.vn")).isNull();
    }

    @Test
    void mauThu_escapeHtmlCuaTenNguoiDung_vaLinkDungDang() {
        MauThu mau = new MauThu("https://ardo.vn/");
        ThuGiaoDich t = mau.xacThucEmail("a@x.vn", "<script>alert(1)</script>", "TOKEN123");
        assertThat(t.html()).doesNotContain("<script>").contains("&lt;script&gt;");
        assertThat(t.text()).contains("https://ardo.vn/xac-thuc-email#ma=TOKEN123");
        assertThat(mau.datLaiMatKhau("a@x.vn", "T").tieuDe()).isEqualTo("Đặt lại mật khẩu Lumor");
        assertThat(mau.daCoTaiKhoan("a@x.vn").tieuDe()).isEqualTo("Bạn đã có tài khoản Lumor");
        assertThat(mau.moiDaCoTaiKhoan("a@x.vn", "An", "Thợ", "Nhà A").tieuDe()).isEqualTo("Nhà A mời bạn vào Lumor");
        assertThat(mau.moiChuaCoTaiKhoan("a@x.vn", "An", "Thợ", "Nhà A").tieuDe()).isEqualTo("Nhà A mời bạn dùng Lumor");
    }
}
