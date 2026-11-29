package com.prj1.ccm.nentang;

import com.prj1.ccm.auth.AuthInterceptor;
import com.prj1.ccm.nguoidung.NguoiDung;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class NenTangController {
    public record YeuCauKhoa(String lyDo) {
    }

    private final NenTangService service;

    public NenTangController(NenTangService service) {
        this.service = service;
    }

    private static NguoiDung nd(HttpServletRequest r) {
        return (NguoiDung) r.getAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }

    @GetMapping("/api/nen-tang/to-chuc")
    public List<NenTangService.ToChucTongQuan> toChuc(@RequestParam(required = false) String q, @RequestParam(required = false) String trangThai,
                                                      HttpServletRequest r) {
        return service.danhSach(nd(r), q, trangThai);
    }

    @PostMapping("/api/nen-tang/to-chuc/{id}/khoa")
    public ResponseEntity<Void> khoa(@PathVariable long id, @RequestBody YeuCauKhoa y, HttpServletRequest r) {
        service.khoa(nd(r), id, y.lyDo(), true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/nen-tang/to-chuc/{id}/mo-khoa")
    public ResponseEntity<Void> moKhoa(@PathVariable long id, HttpServletRequest r) {
        service.khoa(nd(r), id, null, false);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/nen-tang/so-lieu")
    public Map<String, Object> soLieu(HttpServletRequest r) {
        return service.soLieu(nd(r));
    }
}
