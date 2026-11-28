package com.prj1.ccm.tochuc;

import com.prj1.ccm.auth.AuthInterceptor;
import com.prj1.ccm.auth.DangNhapResponse;
import com.prj1.ccm.auth.TaiKhoan;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/to-chuc")
public class ToChucController {
    private final ToChucService service;

    public ToChucController(ToChucService service) {
        this.service = service;
    }

    /** Endpoint mức tài khoản: token chưa chọn tổ chức cũng gọi được. */
    @PostMapping
    public DangNhapResponse tao(@RequestBody YeuCauTaoToChuc yeuCau, HttpServletRequest request) {
        TaiKhoan tk = (TaiKhoan) request.getAttribute(AuthInterceptor.CURRENT_ACCOUNT_ATTRIBUTE);
        return service.tao(tk.id(), yeuCau.ten());
    }

    public record YeuCauTaoToChuc(String ten) {
    }
}
