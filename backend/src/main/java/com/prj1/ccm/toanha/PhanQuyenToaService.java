package com.prj1.ccm.toanha;

import com.prj1.ccm.nguoidung.NguoiDung;
import com.prj1.ccm.nguoidung.VaiTro;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class PhanQuyenToaService {
    private final ToaNhaRepository toaNhaRepository;

    public PhanQuyenToaService(ToaNhaRepository toaNhaRepository) {
        this.toaNhaRepository = toaNhaRepository;
    }

    public List<ToaNha> danhSachToaNhaNguoiDungDuocXem(NguoiDung nguoiDung) {
        return toaNhaRepository.findAllVisibleByNguoiDung(nguoiDung);
    }

    public ToaNha layToaNhaNeuNguoiDungDuocXem(NguoiDung nguoiDung, Long toaNhaId) {
        if (nguoiDung == null || nguoiDung.vaiTro() == VaiTro.QTHT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        ToaNha toaNha = toaNhaRepository.findById(toaNhaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        kiemTraToaThuocToChuc(toaNha, nguoiDung);

        if (toaNhaRepository.existsPhanQuyenToa(nguoiDung.id(), toaNhaId)) {
            return toaNha;
        }

        throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }

    /** Tầng 2 (spec §5.1): toà của tổ chức khác -> 404, không lộ "có tồn tại". */
    private void kiemTraToaThuocToChuc(ToaNha toaNha, NguoiDung nguoiDung) {
        if (!Objects.equals(toaNha.toChucId(), nguoiDung.toChucId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    /** Tầng 3: đối tượng gốc không có toà (hồ sơ người thuê, thợ, thành viên) phải cùng tổ chức -> 404. */
    public void kiemTraCungToChuc(NguoiDung nguoiDung, Long toChucIdCuaDoiTuong) {
        if (nguoiDung == null || nguoiDung.toChucId() == null
                || !Objects.equals(nguoiDung.toChucId(), toChucIdCuaDoiTuong)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    public ToaNha layToaNhaNeuNhanVienDuocXem(NguoiDung nguoiDung, Long toaNhaId) {
        if (nguoiDung == null || (nguoiDung.vaiTro() != VaiTro.CHU
                && nguoiDung.vaiTro() != VaiTro.QUAN_LY)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        return layToaNhaNeuNguoiDungDuocXem(nguoiDung, toaNhaId);
    }
}
