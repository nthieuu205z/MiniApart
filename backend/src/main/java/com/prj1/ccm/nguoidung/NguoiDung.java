package com.prj1.ccm.nguoidung;

/** Thành viên đang chọn: một tài khoản (người) trong một tổ chức, mang vai. QTHT: toChucId = null. */
public record NguoiDung(
        Long id,
        String hoTen,
        String soDienThoai,
        String matKhauHash,
        VaiTro vaiTro,
        TrangThaiNguoiDung trangThai,
        int phienBanToken,
        Long nguoiThueId,
        Long taiKhoanId,
        Long toChucId
) {
    public static final Long TO_CHUC_DEMO = 1L;

    /** Chữ ký cũ cho test/seeder: thành viên cùng id với tài khoản, thuộc tổ chức Demo (QTHT: không tổ chức). */
    public NguoiDung(Long id, String hoTen, String soDienThoai, String matKhauHash, VaiTro vaiTro,
                     TrangThaiNguoiDung trangThai, int phienBanToken, Long nguoiThueId) {
        this(id, hoTen, soDienThoai, matKhauHash, vaiTro, trangThai, phienBanToken, nguoiThueId,
                id, vaiTro == VaiTro.QTHT ? null : TO_CHUC_DEMO);
    }

    public boolean hoatDong() {
        return trangThai == TrangThaiNguoiDung.HOAT_DONG;
    }
}
