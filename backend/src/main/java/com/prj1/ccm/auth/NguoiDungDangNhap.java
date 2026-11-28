package com.prj1.ccm.auth;

import com.prj1.ccm.nguoidung.NguoiDung;
import com.prj1.ccm.nguoidung.TrangThaiNguoiDung;
import com.prj1.ccm.nguoidung.VaiTro;

import java.time.Instant;

/**
 * Tài khoản + thành viên đang chọn khi đăng nhập / xác thực request. Mật khẩu và khoá đăng nhập của TAI_KHOAN;
 * trangThai = BI_KHOA nếu tài khoản hoặc thành viên bị khoá; phienBanToken là của thành viên.
 */
public record NguoiDungDangNhap(
        Long id,
        String hoTen,
        String soDienThoai,
        String matKhauHash,
        VaiTro vaiTro,
        TrangThaiNguoiDung trangThai,
        int phienBanToken,
        Long nguoiThueId,
        int soLanSai,
        Instant lanSaiDauTien,
        Instant khoaDen,
        Long taiKhoanId,
        Long toChucId,
        int phienBanTaiKhoan,
        String email,
        boolean toChucBiKhoa
) {
    /** Chữ ký cũ cho test: tài khoản cùng id với thành viên, tổ chức Demo. */
    public NguoiDungDangNhap(Long id, String hoTen, String soDienThoai, String matKhauHash, VaiTro vaiTro,
                             TrangThaiNguoiDung trangThai, int phienBanToken, Long nguoiThueId,
                             int soLanSai, Instant lanSaiDauTien, Instant khoaDen) {
        this(id, hoTen, soDienThoai, matKhauHash, vaiTro, trangThai, phienBanToken, nguoiThueId,
                soLanSai, lanSaiDauTien, khoaDen, id, vaiTro == VaiTro.QTHT ? null : NguoiDung.TO_CHUC_DEMO,
                0, null, false);
    }

    public boolean hoatDong() {
        return trangThai == TrangThaiNguoiDung.HOAT_DONG;
    }

    public boolean dangBiKhoa(Instant now) {
        return khoaDen != null && now.isBefore(khoaDen);
    }

    public NguoiDung toNguoiDung() {
        return new NguoiDung(id, hoTen, soDienThoai, matKhauHash, vaiTro, trangThai, phienBanToken,
                nguoiThueId, taiKhoanId, toChucId);
    }

    public TaiKhoan taiKhoan() {
        return new TaiKhoan(taiKhoanId, hoTen, email, soDienThoai, "HOAT_DONG", phienBanTaiKhoan);
    }
}
