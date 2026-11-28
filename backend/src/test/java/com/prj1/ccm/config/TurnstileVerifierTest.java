package com.prj1.ccm.config;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class TurnstileVerifierTest {
    @Test
    void chiHopLeKhiCloudflareTraSuccessTrue_loiMangLaKhongHopLe_guiSecretVaToken() throws Exception {
        AtomicReference<String> form = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", ex -> {
            String body = new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            form.set(body);
            byte[] out = (body.contains("response=tot") ? "{\"success\":true}" : "{\"success\":false}").getBytes(StandardCharsets.UTF_8);
            ex.sendResponseHeaders(200, out.length);
            ex.getResponseBody().write(out);
            ex.close();
        });
        server.start();
        try {
            URI url = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
            TurnstileVerifier v = new TurnstileVerifier("bi-mat", url, JsonMapper.builder().build());
            assertThat(v.bat()).isTrue();
            assertThat(v.hopLe("tot", "1.2.3.4")).isTrue();
            assertThat(form.get()).contains("secret=bi-mat").contains("remoteip=1.2.3.4");
            assertThat(v.hopLe("xau", "1.2.3.4")).isFalse();
            assertThat(v.hopLe(null, "1.2.3.4")).isFalse();
            assertThat(new TurnstileVerifier("", url, JsonMapper.builder().build()).bat()).isFalse();
        } finally {
            server.stop(0);
        }
        assertThat(new TurnstileVerifier("bi-mat", URI.create("http://127.0.0.1:1/"), JsonMapper.builder().build()).hopLe("tot", "1.2.3.4")).isFalse();
    }
}
