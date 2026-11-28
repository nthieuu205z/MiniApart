package com.prj1.ccm.tochuc;

import com.prj1.ccm.auth.DangNhapResponse;
import com.prj1.ccm.auth.NguoiDungRepository;
import com.prj1.ccm.auth.XacThucService;
import com.prj1.ccm.nguoithue.NhatKyThaoTacRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.text.Normalizer;
import java.util.Locale;

@Service
public class ToChucService {
    private static final String CHU_SO = "abcdefghijklmnopqrstuvwxyz0123456789";

    private final JdbcTemplate jdbc;
    private final NguoiDungRepository nguoiDungRepo;
    private final XacThucService xacThuc;
    private final NhatKyThaoTacRepository nhatKy;
    private final SecureRandom random = new SecureRandom();

    public ToChucService(JdbcTemplate jdbc, NguoiDungRepository nguoiDungRepo, XacThucService xacThuc, NhatKyThaoTacRepository nhatKy) {
        this.jdbc = jdbc;
        this.nguoiDungRepo = nguoiDungRepo;
        this.xacThuc = xacThuc;
        this.nhatKy = nhatKy;
    }

    /** Tổ chức mới + tài khoản này làm CHU; trả token đã chọn sẵn tổ chức đó (spec §3). */
    @Transactional
    public DangNhapResponse tao(long taiKhoanId, String tenTho) {
        String ten = tenTho == null ? "" : tenTho.trim();
        if (ten.isEmpty() || ten.length() > 255) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tên tổ chức không hợp lệ");
        }
        long toChucId = chenToChuc(ten);
        long nguoiDungId = jdbc.queryForObject("""
                INSERT INTO NGUOI_DUNG(tai_khoan_id, to_chuc_id, ho_ten, so_dien_thoai, vai_tro, trang_thai)
                SELECT id, ?, ho_ten, so_dien_thoai, 'CHU', 'HOAT_DONG' FROM TAI_KHOAN WHERE id = ? RETURNING id
                """, Long.class, toChucId, taiKhoanId);
        nhatKy.ghi(nguoiDungId, "TAO_TO_CHUC", "TO_CHUC:" + toChucId, null, ten);
        return xacThuc.phanHoi(nguoiDungRepo.findThanhVienChoXacThuc(nguoiDungId).orElseThrow());
    }

    private long chenToChuc(String ten) {
        for (int lan = 0; ; lan++) {
            try {
                return jdbc.queryForObject("INSERT INTO TO_CHUC(ma, ten, trang_thai) VALUES (?, ?, 'HOAT_DONG') RETURNING id",
                        Long.class, slug(ten) + "-" + hauTo(), ten);
            } catch (DuplicateKeyException e) {
                if (lan >= 4) throw e;
            }
        }
    }

    static String slug(String ten) {
        String s = Normalizer.normalize(ten.toLowerCase(Locale.ROOT).replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        s = s.length() > 40 ? s.substring(0, 40).replaceAll("-+$", "") : s;
        return s.isEmpty() ? "to-chuc" : s;
    }

    private String hauTo() {
        StringBuilder sb = new StringBuilder(4);
        for (int i = 0; i < 4; i++) sb.append(CHU_SO.charAt(random.nextInt(CHU_SO.length())));
        return sb.toString();
    }
}
