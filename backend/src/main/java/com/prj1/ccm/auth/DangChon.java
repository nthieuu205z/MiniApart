package com.prj1.ccm.auth;

/** Thành viên đang chọn. toChuc = null với thành viên QTHT (vai nền tảng). */
public record DangChon(Long nguoiDungId, String vaiTro, ToChuc toChuc) {
    public record ToChuc(Long id, String ten) {
    }
}
