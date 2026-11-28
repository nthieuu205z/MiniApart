package com.prj1.ccm.email;

import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.util.List;
import java.util.Map;

public class ResendEmail extends EmailQuaHttp {
    private final String apiKey;
    private final String from;

    public ResendEmail(String apiKey, String from, ObjectMapper json) {
        this(URI.create("https://api.resend.com/emails"), apiKey, from, json);
    }

    ResendEmail(URI url, String apiKey, String from, ObjectMapper json) {
        super(url, json);
        this.apiKey = apiKey;
        this.from = from;
    }

    @Override String tenHeader() { return "Authorization"; }

    @Override String giaTriHeader() { return "Bearer " + apiKey; }

    @Override
    Map<String, Object> thanVan(ThuGiaoDich t) {
        return Map.of("from", from, "to", List.of(t.den()), "subject", t.tieuDe(), "html", t.html(), "text", t.text());
    }
}
