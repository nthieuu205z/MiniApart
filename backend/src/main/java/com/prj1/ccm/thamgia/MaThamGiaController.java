package com.prj1.ccm.thamgia;

import com.prj1.ccm.auth.AuthInterceptor;
import com.prj1.ccm.auth.TaiKhoan;
import com.prj1.ccm.nguoidung.NguoiDung;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MaThamGiaController {
    public record YeuCauMa(String ma) {
    }

    private final MaThamGiaService service;

    public MaThamGiaController(MaThamGiaService service) {
        this.service = service;
    }

    private static NguoiDung nd(HttpServletRequest r) {
        return (NguoiDung) r.getAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }

    private static TaiKhoan tk(HttpServletRequest r) {
        return (TaiKhoan) r.getAttribute(AuthInterceptor.CURRENT_ACCOUNT_ATTRIBUTE);
    }

    @PostMapping("/api/ma-tham-gia")
    public ResponseEntity<MaThamGiaService.DaTao> tao(@RequestBody MaThamGiaService.YeuCauTao y, HttpServletRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.tao(nd(r), y));
    }

    @GetMapping("/api/ma-tham-gia")
    public List<MaThamGiaService.Dong> danhSach(HttpServletRequest r) {
        return service.danhSach(nd(r));
    }

    @PostMapping("/api/ma-tham-gia/{id}/thu-hoi")
    public ResponseEntity<Void> thuHoi(@PathVariable long id, HttpServletRequest r) {
        service.thuHoi(nd(r), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/tham-gia/xem")
    public MaThamGiaService.XemTruoc xem(@RequestBody YeuCauMa y, HttpServletRequest r) {
        return service.xem(tk(r), y.ma());
    }

    @PostMapping("/api/tham-gia")
    public MaThamGiaService.KetQuaThamGia thamGia(@RequestBody YeuCauMa y, HttpServletRequest r) {
        return service.thamGia(tk(r), y.ma());
    }
}
