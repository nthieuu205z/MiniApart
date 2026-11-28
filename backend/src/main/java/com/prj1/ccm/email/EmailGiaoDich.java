package com.prj1.ccm.email;

public interface EmailGiaoDich {
    /** Gửi đồng bộ; người gọi dùng {@link ThuBatDongBo} để không chặn request. */
    void gui(ThuGiaoDich thu);
}
