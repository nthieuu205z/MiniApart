package com.prj1.ccm.toanha;

import com.prj1.ccm.nguoidung.NguoiDung;
import com.prj1.ccm.nguoithue.AnhDinhKemService;
import com.prj1.ccm.nguoithue.AnhDinhKemService.AnhPhongNoiDung;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

/** S5: nhân viên của toà bật đăng phòng trống lên cổng công khai, nhập mô tả/tiện ích/ảnh. Mọi lối vào qua layToaNhaNeuNhanVienDuocXem. */
@Service
public class DangPhongService {
    public record ThongTinCongKhai(String moTa, List<String> tienIch, List<Long> anhIds) {}

    private final PhanQuyenToaService phanQuyen;
    private final PhongRepository phongRepository;
    private final DangPhongRepository repo;
    private final AnhDinhKemService anh;

    public DangPhongService(PhanQuyenToaService phanQuyen, PhongRepository phongRepository, DangPhongRepository repo, AnhDinhKemService anh) {
        this.phanQuyen = phanQuyen;
        this.phongRepository = phongRepository;
        this.repo = repo;
        this.anh = anh;
    }

    public boolean toaDangCongKhai(Long toaNhaId, NguoiDung nguoiDung) {
        phanQuyen.layToaNhaNeuNhanVienDuocXem(nguoiDung, toaNhaId);
        return repo.toaDangCongKhai(toaNhaId);
    }

    @Transactional
    public boolean datToaDangCongKhai(Long toaNhaId, Boolean bat, NguoiDung nguoiDung) {
        phanQuyen.layToaNhaNeuNhanVienDuocXem(nguoiDung, toaNhaId);
        if (bat == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu dangCongKhai");
        repo.datDangCongKhai(toaNhaId, bat);
        return bat;
    }

    public ThongTinCongKhai xem(Long phongId, NguoiDung nguoiDung) {
        kiemQuyen(phongId, nguoiDung);
        String[] r = repo.thongTinPhong(phongId).get(0);
        return new ThongTinCongKhai(r[0] == null ? "" : r[0], tachTienIch(r[1]), anh.danhSachAnhPhong(phongId));
    }

    @Transactional
    public ThongTinCongKhai capNhat(Long phongId, String moTa, List<String> tienIch, NguoiDung nguoiDung) {
        kiemQuyen(phongId, nguoiDung);
        String mo = moTa == null ? "" : moTa.strip();
        if (mo.length() > 2000) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Mô tả tối đa 2000 ký tự");
        List<String> ti = (tienIch == null ? List.<String>of() : tienIch).stream().map(String::strip).filter(s -> !s.isEmpty()).distinct().toList();
        if (ti.size() > 20 || ti.stream().anyMatch(s -> s.length() > 40 || s.contains(","))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Tiện ích tối đa 20 thẻ, mỗi thẻ ≤ 40 ký tự và không chứa dấu phẩy");
        }
        repo.capNhatThongTinPhong(phongId, mo.isEmpty() ? null : mo, ti.isEmpty() ? null : String.join(", ", ti));
        return new ThongTinCongKhai(mo, ti, anh.danhSachAnhPhong(phongId));
    }

    public Long taiLenAnh(Long phongId, MultipartFile tep, NguoiDung nguoiDung) {
        kiemQuyen(phongId, nguoiDung);
        return anh.taiLenAnhPhong(phongId, tep);
    }

    public AnhPhongNoiDung docAnh(Long phongId, Long anhId, NguoiDung nguoiDung) {
        kiemQuyen(phongId, nguoiDung);
        return anh.docAnhPhong(phongId, anhId);
    }

    public void xoaAnh(Long phongId, Long anhId, NguoiDung nguoiDung) {
        kiemQuyen(phongId, nguoiDung);
        anh.xoaAnhPhong(phongId, anhId);
    }

    public void doiThuTu(Long phongId, List<Long> anhIds, NguoiDung nguoiDung) {
        kiemQuyen(phongId, nguoiDung);
        anh.doiThuTuAnhPhong(phongId, anhIds);
    }

    private void kiemQuyen(Long phongId, NguoiDung nguoiDung) {
        Phong phong = phongRepository.findById(phongId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        phanQuyen.layToaNhaNeuNhanVienDuocXem(nguoiDung, phong.toaNhaId());
    }

    private static List<String> tachTienIch(String s) {
        return s == null || s.isBlank() ? List.of() : Arrays.stream(s.split(",")).map(String::strip).filter(x -> !x.isEmpty()).toList();
    }
}
