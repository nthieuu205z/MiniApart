package com.prj1.ccm.toanha;

import com.prj1.ccm.auth.AuthInterceptor;
import com.prj1.ccm.nguoidung.NguoiDung;
import com.prj1.ccm.nguoidung.VaiTro;
import com.prj1.ccm.nguoithue.NhatKyThaoTacRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/toa-nha/{toaNhaId}/ben-a")
public class CauHinhBenAController {
    private final CauHinhBenARepository cauHinhBenARepository;
    private final PhanQuyenToaService phanQuyenToaService;
    private final NhatKyThaoTacRepository nhatKyThaoTacRepository;

    public CauHinhBenAController(CauHinhBenARepository cauHinhBenARepository, PhanQuyenToaService phanQuyenToaService,
                                 NhatKyThaoTacRepository nhatKyThaoTacRepository) {
        this.nhatKyThaoTacRepository = nhatKyThaoTacRepository;
        this.cauHinhBenARepository = cauHinhBenARepository;
        this.phanQuyenToaService = phanQuyenToaService;
    }

    @GetMapping
    public CauHinhBenADto layCauHinh(@PathVariable Long toaNhaId, HttpServletRequest request) {
        NguoiDung user = (NguoiDung) request.getAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE);
        kiemTraQuyen(user, toaNhaId);
        return cauHinhBenARepository.findByToaNhaId(toaNhaId)
                .map(CauHinhBenADto::tu)
                .orElse(null);
    }

    @PutMapping
    public CauHinhBenADto luuCauHinh(
            @PathVariable Long toaNhaId,
            @RequestBody YeuCauCauHinhBenA req,
            HttpServletRequest request
    ) {
        NguoiDung user = (NguoiDung) request.getAttribute(AuthInterceptor.CURRENT_USER_ATTRIBUTE);
        kiemTraQuyen(user, toaNhaId);

        if (req.tenChuThe() == null || req.tenChuThe().isBlank()
                || req.maSoDinhDanh() == null || req.maSoDinhDanh().isBlank()
                || req.diaChiLienHe() == null || req.diaChiLienHe().isBlank()
                || req.soDienThoai() == null || req.soDienThoai().isBlank()
                || req.hoTenNguoiKy() == null || req.hoTenNguoiKy().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu thông tin bắt buộc của Bên A (Tên, mã định danh, địa chỉ, số điện thoại, người ký).");
        }

        var cu = cauHinhBenARepository.findByToaNhaId(toaNhaId);
        cauHinhBenARepository.upsert(toaNhaId, req);
        nhatKyThaoTacRepository.ghi(toaNhaId, user.id(), "CAP_NHAT_CAU_HINH_BEN_A", "TOA_NHA:" + toaNhaId,
                cu.map(c -> taiKhoan(c.tenNganHang(), c.soTaiKhoan(), c.chuTaiKhoan())).orElse(null),
                taiKhoan(req.tenNganHang(), req.soTaiKhoan(), req.chuTaiKhoan()), null, null, null, null);
        return cauHinhBenARepository.findByToaNhaId(toaNhaId)
                .map(CauHinhBenADto::tu)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR));
    }

    private static String taiKhoan(String nganHang, String so, String chu) {
        return "nganHang=" + nganHang + ";soTaiKhoan=" + so + ";chuTaiKhoan=" + chu;
    }

    private void kiemTraQuyen(NguoiDung user, Long toaNhaId) {
        if (user == null || (user.vaiTro() != VaiTro.CHU && user.vaiTro() != VaiTro.QUAN_LY)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Không có quyền thao tác cấu hình Bên A.");
        }
        phanQuyenToaService.layToaNhaNeuNhanVienDuocXem(user, toaNhaId);
    }
}
