package com.prj1.ccm.nguoidung;

import com.prj1.ccm.auth.KichHoatTaiKhoanService;
import com.prj1.ccm.auth.PasswordHasher;
import com.prj1.ccm.auth.NguoiDungRepository;
import com.prj1.ccm.auth.SoDienThoaiKey;
import com.prj1.ccm.toanha.ToaNhaRepository;
import com.prj1.ccm.nguoithue.NhatKyThaoTacRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.Arrays;
import java.util.List;

@Service
public class QuanLyNguoiDungService {
    private static final String THONG_BAO_NGUOI_THUE_BAT_BUOC = "Tài khoản người thuê phải gắn với hồ sơ người thuê";
    private static final String THONG_BAO_NGUOI_THUE_DA_GAN = "Hồ sơ người thuê đã được gắn với tài khoản khác";
    private static final String THONG_BAO_THO_KHONG_GAN_TOA_NHA = "Thợ sửa chữa không được gán vào toà nhà";

    private final NguoiDungRepository nguoiDungRepository;
    private final ToaNhaRepository toaNhaRepository;
    private final PasswordHasher passwordHasher;
    private final KichHoatTaiKhoanService kichHoatTaiKhoanService;
    private final NhatKyThaoTacRepository nhatKy;

    public QuanLyNguoiDungService(
            NguoiDungRepository nguoiDungRepository,
            ToaNhaRepository toaNhaRepository,
            PasswordHasher passwordHasher,
            KichHoatTaiKhoanService kichHoatTaiKhoanService,
            NhatKyThaoTacRepository nhatKy
    ) {
        this.nguoiDungRepository = nguoiDungRepository;
        this.toaNhaRepository = toaNhaRepository;
        this.passwordHasher = passwordHasher;
        this.kichHoatTaiKhoanService = kichHoatTaiKhoanService;
        this.nhatKy = nhatKy;
    }

    @Transactional(readOnly = true)
    public List<ThongTinQuanLyNguoiDung> danhSach(NguoiDung nguoiDung) {
        kiemTraQuanTriHeThong(nguoiDung);
        return nguoiDungRepository.findAllTrongToChuc(nguoiDung.toChucId()).stream()
                .map(this::toThongTinQuanLyNguoiDung)
                .toList();
    }

    @Transactional(readOnly = true)
    public ThongTinQuanLyNguoiDung chiTiet(Long nguoiDungId, NguoiDung nguoiDung) {
        kiemTraQuanTriHeThong(nguoiDung);
        return toThongTinQuanLyNguoiDung(layNguoiDung(nguoiDungId, nguoiDung));
    }

    @Transactional(readOnly = true)
    public List<ThongTinVaiTro> danhSachVaiTro(NguoiDung nguoiDung) {
        kiemTraQuanTriHeThong(nguoiDung);
        return Arrays.stream(VaiTro.values())
                .filter(vaiTro -> vaiTro != VaiTro.QTHT)
                .map(ThongTinVaiTro::tuVaiTro)
                .toList();
    }

    @Transactional
    public ThongTinQuanLyNguoiDung tao(YeuCauQuanLyNguoiDung yeuCau, NguoiDung nguoiDung) {
        kiemTraQuanTriHeThong(nguoiDung);
        xacThucYeuCau(yeuCau);
        String soDienThoai = SoDienThoaiKey.tu(yeuCau.soDienThoai());
        if (nguoiDungRepository.findBySoDienThoai(soDienThoai).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng");
        }

        List<Long> toaNhaIds = chuanHoaToaNhaIds(yeuCau.toaNhaIds(), nguoiDung);
        kiemTraPhanQuyenToaTheoVaiTro(yeuCau.vaiTro(), toaNhaIds);
        Long nguoiThueId = chuanHoaNguoiThueId(yeuCau, null, nguoiDung);
        NguoiDung moi = new NguoiDung(
                null,
                yeuCau.hoTen(),
                soDienThoai,
                passwordHasher.hash(maNgauNhienDeVoHieuHoaMatKhauBanDau()),
                yeuCau.vaiTro(),
                TrangThaiNguoiDung.HOAT_DONG,
                0,
                nguoiThueId,
                null,
                nguoiDung.toChucId()
        );
        Long nguoiDungId;
        try {
            nguoiDungId = nguoiDungRepository.insert(moi);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, THONG_BAO_NGUOI_THUE_DA_GAN, exception);
        }
        nguoiDungRepository.capNhatQuyenToa(nguoiDungId, toaNhaIds);
        NguoiDung nguoiDungMoi = layNguoiDung(nguoiDungId, nguoiDung);
        kichHoatTaiKhoanService.taoMaKichHoat(nguoiDungMoi);
        return toThongTinQuanLyNguoiDung(nguoiDungMoi);
    }

    @Transactional
    public ThongTinQuanLyNguoiDung capNhat(Long nguoiDungId, YeuCauQuanLyNguoiDung yeuCau, NguoiDung nguoiDung) {
        kiemTraQuanTriHeThong(nguoiDung);
        xacThucYeuCau(yeuCau);
        NguoiDung hienTai = layNguoiDung(nguoiDungId, nguoiDung);
        List<Long> toaNhaIdsCu = nguoiDungRepository.findPhanQuyenToaIds(nguoiDungId);
        String soDienThoai = SoDienThoaiKey.tu(yeuCau.soDienThoai());

        if (!hienTai.soDienThoai().equals(soDienThoai)
                && nguoiDungRepository.existsBySoDienThoaiExceptId(soDienThoai, nguoiDungId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Số điện thoại đã được sử dụng");
        }

        List<Long> toaNhaIds = chuanHoaToaNhaIds(yeuCau.toaNhaIds(), nguoiDung);
        kiemTraPhanQuyenToaTheoVaiTro(yeuCau.vaiTro(), toaNhaIds);
        Long nguoiThueId = chuanHoaNguoiThueId(yeuCau, nguoiDungId, nguoiDung);
        if (!hienTai.soDienThoai().equals(soDienThoai)) {
            nguoiDungRepository.capNhatSoDienThoaiDangNhap(
                    SoDienThoaiKey.tu(hienTai.soDienThoai()),
                    soDienThoai
            );
        }
        try {
            nguoiDungRepository.capNhatThongTinNguoiDung(nguoiDungId, yeuCau.hoTen(), soDienThoai, yeuCau.vaiTro(), nguoiThueId);
        } catch (DataIntegrityViolationException exception) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, THONG_BAO_NGUOI_THUE_DA_GAN, exception);
        }
        nguoiDungRepository.capNhatQuyenToa(nguoiDungId, toaNhaIds);
        if (hienTai.vaiTro() != yeuCau.vaiTro() || !new java.util.HashSet<>(toaNhaIdsCu).equals(new java.util.HashSet<>(toaNhaIds))
                || !java.util.Objects.equals(hienTai.nguoiThueId(), nguoiThueId)) {
            nhatKy.ghi(nguoiDung.id(), "DOI_QUYEN_TAI_KHOAN", "NGUOI_DUNG:" + nguoiDungId,
                    "vaiTro=" + hienTai.vaiTro() + ";toaNhaIds=" + toaNhaIdsCu + ";nguoiThueId=" + hienTai.nguoiThueId(),
                    "vaiTro=" + yeuCau.vaiTro() + ";toaNhaIds=" + toaNhaIds + ";nguoiThueId=" + nguoiThueId);
        }
        return toThongTinQuanLyNguoiDung(layNguoiDung(nguoiDungId, nguoiDung));
    }

    @Transactional
    public ThongTinQuanLyNguoiDung khoa(Long nguoiDungId, NguoiDung nguoiDung) {
        kiemTraQuanTriHeThong(nguoiDung);
        layNguoiDung(nguoiDungId, nguoiDung);
        nguoiDungRepository.khoaNguoiDung(nguoiDungId);
        return toThongTinQuanLyNguoiDung(layNguoiDung(nguoiDungId, nguoiDung));
    }

    /** H13: QTHT không còn quản lý người dùng nghiệp vụ; Chủ làm trong tổ chức của mình tới khi S3 thay bằng màn Thành viên. */
    private void kiemTraQuanTriHeThong(NguoiDung nguoiDung) {
        if (nguoiDung == null || nguoiDung.vaiTro() != VaiTro.CHU) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void xacThucYeuCau(YeuCauQuanLyNguoiDung yeuCau) {
        if (yeuCau == null
                || yeuCau.hoTen() == null || yeuCau.hoTen().isBlank()
                || yeuCau.soDienThoai() == null || yeuCau.soDienThoai().isBlank()
                || yeuCau.vaiTro() == null
                || yeuCau.vaiTro() == VaiTro.QTHT) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Yêu cầu không hợp lệ");
        }
    }

    private NguoiDung layNguoiDung(Long nguoiDungId, NguoiDung nguoiGoi) {
        return nguoiDungRepository.findById(nguoiDungId)
                .filter(thanhVien -> java.util.Objects.equals(thanhVien.toChucId(), nguoiGoi.toChucId()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private List<Long> chuanHoaToaNhaIds(List<Long> toaNhaIds, NguoiDung nguoiGoi) {
        if (toaNhaIds == null || toaNhaIds.isEmpty()) {
            return List.of();
        }

        LinkedHashSet<Long> uniqueIds = new LinkedHashSet<>();
        for (Long toaNhaId : toaNhaIds) {
            if (toaNhaId == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Yêu cầu không hợp lệ");
            }
            if (toaNhaRepository.findById(toaNhaId)
                    .filter(toa -> java.util.Objects.equals(toa.toChucId(), nguoiGoi.toChucId())).isEmpty()) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            uniqueIds.add(toaNhaId);
        }
        return List.copyOf(uniqueIds);
    }

    private Long chuanHoaNguoiThueId(YeuCauQuanLyNguoiDung yeuCau, Long nguoiDungId, NguoiDung nguoiGoi) {
        if (yeuCau.vaiTro() != VaiTro.NGUOI_THUE) {
            return null;
        }
        if (yeuCau.nguoiThueId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, THONG_BAO_NGUOI_THUE_BAT_BUOC);
        }
        if (!nguoiDungRepository.existsNguoiThueById(yeuCau.nguoiThueId(), nguoiGoi.toChucId())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
        if (nguoiDungRepository.existsNguoiDungByNguoiThueIdExceptId(yeuCau.nguoiThueId(), nguoiDungId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, THONG_BAO_NGUOI_THUE_DA_GAN);
        }
        return yeuCau.nguoiThueId();
    }

    private void kiemTraPhanQuyenToaTheoVaiTro(VaiTro vaiTro, List<Long> toaNhaIds) {
        if (vaiTro == VaiTro.THO && !toaNhaIds.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, THONG_BAO_THO_KHONG_GAN_TOA_NHA);
        }
    }

    private ThongTinQuanLyNguoiDung toThongTinQuanLyNguoiDung(NguoiDung nguoiDung) {
        return ThongTinQuanLyNguoiDung.tuNguoiDung(
                nguoiDung,
                nguoiDungRepository.findPhanQuyenToaIds(nguoiDung.id())
        );
    }

    private String maNgauNhienDeVoHieuHoaMatKhauBanDau() {
        return java.util.UUID.randomUUID().toString();
    }
}
