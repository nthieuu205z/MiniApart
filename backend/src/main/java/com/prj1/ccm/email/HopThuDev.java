package com.prj1.ccm.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Chỉ cho local/test: không gửi đi đâu, ghi link ra log và giữ 20 thư gần nhất. */
public class HopThuDev implements EmailGiaoDich {
    private static final Logger LOG = LoggerFactory.getLogger(HopThuDev.class);
    private static final Pattern LIEN_KET = Pattern.compile("https?://\\S+");
    private final List<ThuGiaoDich> gan = new ArrayList<>();

    @Override
    public void gui(ThuGiaoDich thu) {
        Matcher m = LIEN_KET.matcher(thu.text());
        LOG.info("HopThuDev den={} tieuDe=\"{}\" lienKet={}", thu.den(), thu.tieuDe(), m.find() ? m.group() : "-");
        synchronized (gan) {
            gan.add(thu);
            if (gan.size() > 20) gan.remove(0);
        }
    }

    public List<ThuGiaoDich> thuGanNhat() {
        synchronized (gan) {
            return List.copyOf(gan);
        }
    }

    /** Thư mới nhất gửi tới địa chỉ này, hoặc null. */
    public ThuGiaoDich thuCuoiCho(String den) {
        List<ThuGiaoDich> ds = thuGanNhat();
        for (int i = ds.size() - 1; i >= 0; i--) if (ds.get(i).den().equalsIgnoreCase(den)) return ds.get(i);
        return null;
    }
}
