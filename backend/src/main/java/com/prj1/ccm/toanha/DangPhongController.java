package com.prj1.ccm.toanha;

import com.prj1.ccm.auth.AuthInterceptor;
import com.prj1.ccm.nguoidung.NguoiDung;
import com.prj1.ccm.toanha.DangPhongService.ThongTinCongKhai;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class DangPhongController {
    public record YeuCauDangToa(Boolean dangCongKhai) {}
    public record YeuCauThongTin(String moTa, List<String> tienIch) {}
    public record YeuCauThuTu(List<Long> anhIds) {}

    private final DangPhongService service;

    public DangPhongController(DangPhongService service) { this.service = service; }

    @GetMapping("/toa-nha/{toaNhaId}/dang-cong-khai")
    public Map<String, Boolean> xemToa(@PathVariable Long toaNhaId, HttpServletRequest request) {
        return Map.of("dangCongKhai", service.toaDangCongKhai(toaNhaId, nguoiDung(request)));
    }

    @PutMapping("/toa-nha/{toaNhaId}/dang-cong-khai")
    public Map<String, Boolean> datToa(@PathVariable Long toaNhaId, @RequestBody YeuCauDangToa yeuCau, HttpServletRequest request) {
        return Map.of("dangCongKhai", service.datToaDangCongKhai(toaNhaId, yeuCau.dangCongKhai(), nguoiDung(request)));
    }

    @GetMapping("/phong/{phongId}/thong-tin-cong-khai")
    public ThongTinCongKhai xemPhong(@PathVariable Long phongId, HttpServletRequest request) {
        return service.xem(phongId, nguoiDung(request));
    }

    @PutMapping("/phong/{phongId}/thong-tin-cong-khai")
    public ThongTinCongKhai capNhatPhong(@PathVariable Long phongId, @RequestBody YeuCauThongTin yeuCau, HttpServletRequest request) {
        return service.capNhat(phongId, yeuCau.moTa(), yeuCau.tienIch(), nguoiDung(request));
    }

    @PostMapping(value = "/phong/{phongId}/anh", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Long>> taiAnh(@PathVariable Long phongId, @RequestParam("tep") MultipartFile tep, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", service.taiLenAnh(phongId, tep, nguoiDung(request))));
    }

    @GetMapping("/phong/{phongId}/anh/{anhId}")
    public ResponseEntity<byte[]> xemAnh(@PathVariable Long phongId, @PathVariable Long anhId, HttpServletRequest request) {
        var a = service.docAnh(phongId, anhId, nguoiDung(request));
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(a.loai())).header("Cache-Control", "private, no-store").body(a.duLieu());
    }

    @DeleteMapping("/phong/{phongId}/anh/{anhId}")
    public ResponseEntity<Void> xoaAnh(@PathVariable Long phongId, @PathVariable Long anhId, HttpServletRequest request) {
        service.xoaAnh(phongId, anhId, nguoiDung(request));
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/phong/{phongId}/anh/thu-tu")
    public ResponseEntity<Void> doiThuTu(@PathVariable Long phongId, @RequestBody YeuCauThuTu yeuCau, HttpServletRequest request) {
        service.doiThuTu(phongId, yeuCau.anhIds(), nguoiDung(request));
        return ResponseEntity.noContent().build();
    }

    private NguoiDung nguoiDung(HttpServletRequest request) {
        return (NguoiDung) request.getAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }
}
