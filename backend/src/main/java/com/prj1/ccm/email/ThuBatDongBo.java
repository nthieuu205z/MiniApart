package com.prj1.ccm.email;

import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Gửi thư ngoài request để thời gian phản hồi không lộ email có tồn tại; chờ commit rồi mới gửi.
 * shortcut: một luồng, không thử lại, mất thư nếu tiến trình tắt giữa chừng; chuyển sang hàng đợi DB khi cần bảo đảm giao.
 */
@Component
public class ThuBatDongBo {
    private static final Logger LOG = LoggerFactory.getLogger(ThuBatDongBo.class);
    private final EmailGiaoDich email;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "gui-thu");
        t.setDaemon(true);
        return t;
    });

    public ThuBatDongBo(EmailGiaoDich email) {
        this.email = email;
    }

    public void gui(ThuGiaoDich thu) {
        Runnable xep = () -> executor.execute(() -> {
            try {
                email.gui(thu);
            } catch (RuntimeException e) {
                LOG.warn("Gửi thư thất bại: {}", e.getMessage()); // thông điệp không chứa link
            }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    xep.run();
                }
            });
        } else {
            xep.run();
        }
    }

    @PreDestroy
    void dong() {
        executor.shutdown();
    }
}
