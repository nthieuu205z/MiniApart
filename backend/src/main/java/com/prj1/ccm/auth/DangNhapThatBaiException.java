package com.prj1.ccm.auth;

public class DangNhapThatBaiException extends RuntimeException {
    public DangNhapThatBaiException() {
        super("Email, số điện thoại hoặc mật khẩu không đúng");
    }
}
