package com.prj1.ccm.quyen;

import com.prj1.ccm.auth.JwtTokenService;
import com.prj1.ccm.auth.NguoiDungRepository;
import com.prj1.ccm.support.HaiToChucFixture;
import com.prj1.ccm.support.TestPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

/** Chủ đóng yêu cầu sửa chữa trong phạm vi tổ chức; sửa tài khoản nhận tiền của toà để lại nhật ký. */
@Testcontainers
@SpringBootTest(properties = "app.nhac-tien.enabled=false")
@AutoConfigureMockMvc
class LoQuyenKyIntegrationTest {
    @Container
    static final TestPostgres POSTGRES = new TestPostgres("postgres:17-alpine");

    @DynamicPropertySource
    static void ds(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtTokenService tokens;
    @Autowired NguoiDungRepository thanhVienRepo;

    @Test
    void chuDongYeuCauTrongToaMinh_chuToChucKhacBiChan() throws Exception {
        var f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo);
        jdbc.update("UPDATE YEU_CAU_SUA_CHUA SET trang_thai = 'CHO_XAC_NHAN' WHERE id = ?", f.a.yeuCauId());
        jdbc.update("INSERT INTO PHAN_QUYEN_TOA(nguoi_dung_id, toa_nha_id) VALUES (?, ?)", f.a.thanhVien().get("CHU"), f.a.toaNhaId());
        String url = "/api/yeu-cau-sua-chua/" + f.a.yeuCauId() + "/xac-nhan-dong";

        int chuB = mvc.perform(post(url).header("Authorization", "Bearer " + f.token(f.b.thanhVien().get("CHU"))))
                .andReturn().getResponse().getStatus();
        assertThat(chuB).isEqualTo(404);
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM YEU_CAU_SUA_CHUA WHERE id = ?", String.class, f.a.yeuCauId()))
                .isEqualTo("CHO_XAC_NHAN");

        assertThat(mvc.perform(post(url).header("Authorization", "Bearer " + f.token(f.a.thanhVien().get("CHU"))))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
        assertThat(jdbc.queryForObject("SELECT trang_thai FROM YEU_CAU_SUA_CHUA WHERE id = ?", String.class, f.a.yeuCauId()))
                .isEqualTo("DA_DONG");
    }

    @Test
    void suaSoTaiKhoanToaGhiNhatKyTruocSau() throws Exception {
        var f = new HaiToChucFixture(jdbc, tokens, thanhVienRepo);
        String body = """
                {"maToa":"TA","ten":"Toa A","diaChi":"HN","soTang":3,"ngayChotSo":25,"soNgayHanTt":7,
                 "maNganHang":"970436","tkNganHang":"123456789","nguongThatThoat":100000,"batBuocAnhCongTo":false}
                """;
        assertThat(mvc.perform(put("/api/toa-nha/" + f.a.toaNhaId()).contentType(MediaType.APPLICATION_JSON).content(body)
                        .header("Authorization", "Bearer " + f.token(f.a.thanhVien().get("QL"))))
                .andReturn().getResponse().getStatus()).isEqualTo(200);
        var nhatKy = jdbc.queryForMap("SELECT gia_tri_truoc, gia_tri_sau FROM NHAT_KY_THAO_TAC WHERE toa_nha_id = ? AND hanh_dong = 'CAP_NHAT_TOA_NHA'",
                f.a.toaNhaId());
        assertThat(nhatKy.get("gia_tri_truoc").toString()).contains("9704000000000001").contains("970422");
        assertThat(nhatKy.get("gia_tri_sau").toString()).contains("123456789").contains("970436");
    }
}
