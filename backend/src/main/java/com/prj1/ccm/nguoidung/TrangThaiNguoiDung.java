package com.prj1.ccm.nguoidung;

public enum TrangThaiNguoiDung {
    HOAT_DONG("Hoạt động"),
    BI_KHOA("Bị khoá"),
    CHO_NHAN("Chờ nhận"),
    CHO_DUYET("Chờ duyệt");

    private final String tenHienThi;

    TrangThaiNguoiDung(String tenHienThi) {
        this.tenHienThi = tenHienThi;
    }

    public String tenHienThi() {
        return tenHienThi;
    }
}
