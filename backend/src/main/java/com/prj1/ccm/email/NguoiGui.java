package com.prj1.ccm.email;

/** Tách "Lumor <no-reply@x.vn>" thành tên + địa chỉ (Brevo cần hai trường). */
final class NguoiGui {
    private NguoiGui() {
    }

    static String diaChi(String from) {
        int a = from.indexOf('<'), b = from.indexOf('>');
        return a >= 0 && b > a ? from.substring(a + 1, b).trim() : from.trim();
    }

    static String ten(String from) {
        int a = from.indexOf('<');
        return a > 0 ? from.substring(0, a).trim() : "Lumor";
    }
}
