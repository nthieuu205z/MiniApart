package com.prj1.ccm.auth;

/** Một người, dùng cho mọi tổ chức (spec §2). */
public record TaiKhoan(Long id, String hoTen, String email, String soDienThoai, String trangThai, int phienBanToken) {
}
