package com.prj1.ccm.email;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Năm mẫu thư giao dịch (spec §8): bản text thuần + HTML. Mọi giá trị người dùng nhập đều được escape trong HTML. */
@Component
public class MauThu {
    private final String goc;

    public MauThu(@Value("${app.lien-ket.public-url}") String publicUrl) {
        this.goc = publicUrl.replaceAll("/+$", "");
    }

    public String lienKet(String trang, String ma) {
        return goc + trang + (ma == null ? "" : "#ma=" + ma);
    }

    public ThuGiaoDich xacThucEmail(String den, String hoTen, String ma) {
        return thu(den, "Xác nhận email để bắt đầu dùng Lumor",
                "Chào " + hoTen + ", bấm nút dưới để xác nhận email và đặt mật khẩu. Link dùng được 24 giờ. "
                        + "Không phải bạn đăng ký thì bỏ qua thư này.",
                "Xác nhận email và đặt mật khẩu", lienKet("/xac-thuc-email", ma));
    }

    public ThuGiaoDich daCoTaiKhoan(String den) {
        return thu(den, "Bạn đã có tài khoản Lumor",
                "Email này đã có tài khoản Lumor. Đăng nhập hoặc dùng Quên mật khẩu.", "Đăng nhập Lumor", lienKet("/dang-nhap", null));
    }

    public ThuGiaoDich moiDaCoTaiKhoan(String den, String nguoiMoi, String vaiTro, String toChuc) {
        return thu(den, toChuc + " mời bạn vào Lumor",
                nguoiMoi + " mời bạn làm " + vaiTro + " tại " + toChuc + ". Mở Lumor để Nhận hoặc Từ chối.",
                "Mở Lumor", lienKet("/dang-nhap", null));
    }

    public ThuGiaoDich moiChuaCoTaiKhoan(String den, String nguoiMoi, String vaiTro, String toChuc) {
        return thu(den, toChuc + " mời bạn dùng Lumor",
                nguoiMoi + " mời bạn làm " + vaiTro + " tại " + toChuc
                        + ". Đăng ký Lumor bằng đúng email này trong 7 ngày để nhận lời mời.",
                "Đăng ký Lumor", lienKet("/dang-ky", null));
    }

    public ThuGiaoDich datLaiMatKhau(String den, String ma) {
        return thu(den, "Đặt lại mật khẩu Lumor",
                "Có yêu cầu đặt lại mật khẩu. Link dùng được 30 phút. Không phải bạn thì bỏ qua, mật khẩu cũ vẫn giữ.",
                "Đặt lại mật khẩu", lienKet("/dat-lai-mat-khau", ma));
    }

    private ThuGiaoDich thu(String den, String tieuDe, String than, String nut, String url) {
        String text = than + "\n\n" + nut + ": " + url + "\n\nLumor";
        String html = "<div style=\"font-family:'Be Vietnam Pro',Arial,sans-serif;color:#14181D;max-width:480px\">"
                + "<h2 style=\"margin:0 0 16px\">Lumor</h2><p>" + esc(than) + "</p>"
                + "<p><a href=\"" + esc(url) + "\" style=\"display:inline-block;background:#14181D;color:#fff;"
                + "padding:12px 20px;border-radius:6px;text-decoration:none\">" + esc(nut) + "</a></p>"
                + "<p style=\"color:#666;font-size:12px\">Nếu nút không mở được, dán link này vào trình duyệt: " + esc(url) + "</p></div>";
        return new ThuGiaoDich(den, tieuDe, html, text);
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
