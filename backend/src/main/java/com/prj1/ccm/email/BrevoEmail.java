package com.prj1.ccm.email;

import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.List;
import java.util.Map;

public class BrevoEmail extends EmailQuaHttp {
    private final String apiKey;
    private final String from;

    public BrevoEmail(String apiKey, String from, ObjectMapper json) {
        this(URI.create("https://api.brevo.com/v3/smtp/email"), apiKey, from, json);
    }

    BrevoEmail(URI url, String apiKey, String from, ObjectMapper json) {
        super(url, json);
        this.apiKey = apiKey;
        this.from = from;
    }

    @Override String tenHeader() { return "api-key"; }

    @Override String giaTriHeader() { return apiKey; }

    @Override
    Map<String, Object> thanVan(ThuGiaoDich t) {
        return Map.of("sender", Map.of("name", NguoiGui.ten(from), "email", NguoiGui.diaChi(from)),
                "to", List.of(Map.of("email", t.den())), "subject", t.tieuDe(),
                "htmlContent", t.html(), "textContent", t.text());
    }
}
