package com.prj1.ccm.auth;

/** Chỗ cắm cho S3 (nhận lời mời bằng email đang chờ): chạy ngay sau khi kích hoạt tài khoản, cùng transaction. Mặc định không có bản nào. */
public interface SauXacThucEmail {
    void sauXacThuc(long taiKhoanId, String email);
}
