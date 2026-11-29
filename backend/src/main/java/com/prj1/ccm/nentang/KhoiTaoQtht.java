package com.prj1.ccm.nentang;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** {@code --ardo.khoi-tao-qtht=<email>} hoặc biến môi trường {@code ARDO_QTHT_EMAIL}; mặc định không làm gì. */
@Component
class KhoiTaoQtht implements ApplicationRunner {
    private static final Logger LOG = LoggerFactory.getLogger(KhoiTaoQtht.class);
    private final NenTangService service;
    private final String email;

    KhoiTaoQtht(NenTangService service, @Value("${ardo.khoi-tao-qtht:${ARDO_QTHT_EMAIL:}}") String email) {
        this.service = service;
        this.email = email;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank()) return;
        // link là bí mật dùng một lần: chỉ in ở đây, không ghi vào nơi khác
        service.khoiTaoQtht(email).ifPresentOrElse(
                lienKet -> LOG.warn("Khởi tạo QTHT: mở link này một lần để đặt mật khẩu và kích hoạt: {}", lienKet),
                () -> LOG.info("Khởi tạo QTHT: tài khoản đã kích hoạt, không cấp link mới"));
    }
}
