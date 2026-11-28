package com.prj1.ccm.auth;

import com.fasterxml.jackson.annotation.JsonAlias;

/** dinhDanh: email, hoặc SĐT của tài khoản cũ. "soDienThoai" là bí danh tới khi S4 xong. */
public record DangNhapRequest(@JsonAlias("soDienThoai") String dinhDanh, String matKhau) {
}
