package com.prj1.ccm.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.ObjectMapper;

@Configuration
public class EmailConfig {
    @Bean
    EmailGiaoDich emailGiaoDich(@Value("${app.email.provider:log}") String provider,
                                @Value("${app.email.api-key:}") String apiKey,
                                @Value("${app.email.from:Lumor <no-reply@localhost>}") String from,
                                ObjectMapper json) {
        return switch (provider.toLowerCase()) {
            case "log" -> new HopThuDev();
            case "brevo" -> new BrevoEmail(apiKey, from, json);
            case "resend" -> new ResendEmail(apiKey, from, json);
            default -> throw new IllegalStateException("ARDO_EMAIL_PROVIDER phải là brevo, resend hoặc log");
        };
    }
}
