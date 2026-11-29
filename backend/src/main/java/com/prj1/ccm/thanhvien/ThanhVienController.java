package com.prj1.ccm.thanhvien;

import com.prj1.ccm.auth.AuthInterceptor;
import com.prj1.ccm.auth.DangNhapResponse;
import com.prj1.ccm.auth.TaiKhoan;
import com.prj1.ccm.nguoidung.NguoiDung;
import com.prj1.ccm.nguoidung.ThongTinVaiTro;
import com.prj1.ccm.nguoidung.VaiTro;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@RestController
public class ThanhVienController {
    public record YeuCauMoi(String email, String vaiTro, Long toaNhaId, Long nguoiThueId) {
    }

    public record YeuCauDoiToa(List<Long> toaNhaIds) {
    }

    private final ThanhVienService service;

    public ThanhVienController(ThanhVienService service) {
        this.service = service;
    }

    private static NguoiDung nd(HttpServletRequest r) {
        return (NguoiDung) r.getAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE);
    }

    @GetMapping("/api/thanh-vien")
    public List<ThanhVienService.Dong> danhSach(@RequestParam(required = false) String trangThai, HttpServletRequest r) {
        return service.danhSach(nd(r), trangThai);
    }

    /** Luôn 202 cùng một thân: không cho người mời dò email nào đã có tài khoản (E7). */
    @PostMapping("/api/thanh-vien/moi")
    public ResponseEntity<Map<String, Boolean>> moi(@RequestBody YeuCauMoi y, HttpServletRequest r) {
        service.moi(nd(r), y.email(), y.vaiTro(), y.toaNhaId(), y.nguoiThueId());
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("daGui", true));
    }

    @PostMapping("/api/thanh-vien/{id}/duyet")
    public ResponseEntity<Void> duyet(@PathVariable long id, HttpServletRequest r) {
        service.duyet(nd(r), id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/thanh-vien/{id}/tu-choi")
    public ResponseEntity<Void> tuChoi(@PathVariable long id, HttpServletRequest r) {
        service.tuChoi(nd(r), id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/api/thanh-vien/{id}/toa-nha")
    public ResponseEntity<Void> doiToa(@PathVariable long id, @RequestBody YeuCauDoiToa y, HttpServletRequest r) {
        service.doiToa(nd(r), id, y.toaNhaIds());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/thanh-vien/{id}/khoa")
    public ResponseEntity<Void> khoa(@PathVariable long id, HttpServletRequest r) {
        service.khoa(nd(r), id, true);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/thanh-vien/{id}/mo-khoa")
    public ResponseEntity<Void> moKhoa(@PathVariable long id, HttpServletRequest r) {
        service.khoa(nd(r), id, false);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/thanh-vien/{id}/cap-lai-mat-khau")
    public Map<String, String> capLai(@PathVariable long id, HttpServletRequest r) {
        return Map.of("lienKet", service.capLaiMatKhau(nd(r), id));
    }

    /** Mã vai trò + nhãn cho form (frontend hiện có dùng); chỉ CHU. */
    @GetMapping("/api/nguoi-dung/vai-tro")
    public List<ThongTinVaiTro> vaiTro(HttpServletRequest r) {
        if (nd(r) == null || nd(r).vaiTro() != VaiTro.CHU) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        return Arrays.stream(VaiTro.values()).filter(v -> v != VaiTro.QTHT).map(ThongTinVaiTro::tuVaiTro).toList();
    }

    private static long taiKhoanId(HttpServletRequest r) {
        return ((TaiKhoan) r.getAttribute(AuthInterceptor.CURRENT_ACCOUNT_ATTRIBUTE)).id();
    }

    @PostMapping("/api/tai-khoan/loi-moi/{nguoiDungId}/nhan")
    public DangNhapResponse nhan(@PathVariable long nguoiDungId, HttpServletRequest r) {
        return service.nhanLoiMoi(taiKhoanId(r), nguoiDungId);
    }

    @PostMapping("/api/tai-khoan/loi-moi/{nguoiDungId}/tu-choi")
    public ResponseEntity<Void> tuChoiLoiMoi(@PathVariable long nguoiDungId, HttpServletRequest r) {
        service.tuChoiLoiMoi(taiKhoanId(r), nguoiDungId);
        return ResponseEntity.noContent().build();
    }
}
