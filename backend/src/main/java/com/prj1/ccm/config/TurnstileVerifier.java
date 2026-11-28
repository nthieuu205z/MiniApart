package com.prj1.ccm.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/** Cloudflare Turnstile, tuỳ chọn: chỉ bật khi có ARDO_TURNSTILE_SECRET. */
@Component
public class TurnstileVerifier {
    private final String secret;
    private final URI url;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newHttpClient();

    @org.springframework.beans.factory.annotation.Autowired
    public TurnstileVerifier(@Value("${app.turnstile.secret:}") String secret, ObjectMapper json) {
        this(secret, URI.create("https://challenges.cloudflare.com/turnstile/v0/siteverify"), json);
    }

    TurnstileVerifier(String secret, URI url, ObjectMapper json) {
        this.secret = secret;
        this.url = url;
        this.json = json;
    }

    public boolean bat() {
        return !secret.isBlank();
    }

    /** Lỗi mạng tính là không đạt (đóng cửa): thà chặn nhầm một lần còn hơn mở cửa cho bot. */
    public boolean hopLe(String token, String ip) {
        if (token == null || token.isBlank() || token.length() > 4096) return false;
        try {
            String form = "secret=" + URLEncoder.encode(secret, StandardCharsets.UTF_8)
                    + "&response=" + URLEncoder.encode(token, StandardCharsets.UTF_8)
                    + "&remoteip=" + URLEncoder.encode(ip, StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(5))
                    .header("Content-Type", "application/x-www-form-urlencoded").POST(HttpRequest.BodyPublishers.ofString(form)).build();
            return json.readTree(http.send(req, HttpResponse.BodyHandlers.ofString()).body()).path("success").asBoolean(false);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
