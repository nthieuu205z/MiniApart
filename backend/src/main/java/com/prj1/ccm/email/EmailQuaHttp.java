package com.prj1.ccm.email;

import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/** Phần chung của Brevo/Resend: một POST JSON có một header xác thực. Lỗi chỉ nêu mã trạng thái, không kèm nội dung thư. */
abstract class EmailQuaHttp implements EmailGiaoDich {
    private final URI url;
    private final ObjectMapper json;
    private final HttpClient http = HttpClient.newHttpClient();

    EmailQuaHttp(URI url, ObjectMapper json) {
        this.url = url;
        this.json = json;
    }

    abstract String tenHeader();

    abstract String giaTriHeader();

    abstract Map<String, Object> thanVan(ThuGiaoDich thu);

    @Override
    public void gui(ThuGiaoDich thu) {
        try {
            HttpRequest req = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(10))
                    .header("Content-Type", "application/json").header(tenHeader(), giaTriHeader())
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(thanVan(thu)))).build();
            int ma = http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (ma / 100 != 2) throw new IllegalStateException("Nhà cung cấp email trả " + ma);
        } catch (IOException e) {
            throw new IllegalStateException("Không gửi được thư: " + e.getClass().getSimpleName());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Gửi thư bị ngắt");
        }
    }
}
