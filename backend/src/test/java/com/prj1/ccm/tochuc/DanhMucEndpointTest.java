package com.prj1.ccm.tochuc;

import com.prj1.ccm.support.EndpointDanhMuc;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/** Thêm endpoint mới mà không khai báo trong tach-to-chuc/endpoints.txt (quét tách tổ chức hoặc MIEN) thì đỏ. */
@Testcontainers
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class DanhMucEndpointTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new com.prj1.ccm.support.TestPostgres("postgres:17-alpine");

    @Autowired RequestMappingHandlerMapping mapping;

    @DynamicPropertySource
    static void ds(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        r.add("spring.datasource.username", POSTGRES::getUsername);
        r.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Test
    void moiHandlerPhaiDuocKhaiBao_vaKhongConDongThua() {
        TreeSet<String> that = EndpointDanhMuc.handlerThat(mapping);
        TreeSet<String> khaiBao = new TreeSet<>(EndpointDanhMuc.nghiepVu());
        khaiBao.addAll(EndpointDanhMuc.mien());
        khaiBao.addAll(EndpointDanhMuc.taiKhoan());
        TreeSet<String> chuaKhaiBao = new TreeSet<>(that);
        chuaKhaiBao.removeAll(khaiBao);
        TreeSet<String> thua = new TreeSet<>(khaiBao);
        thua.removeAll(that);
        assertThat(chuaKhaiBao).as("endpoint chưa khai báo trong tach-to-chuc/endpoints.txt").isEmpty();
        assertThat(thua).as("dòng khai báo không còn handler").isEmpty();
    }

    @Test
    void moiEndpointGhiCoThanMau_vaKhongConDongThua() {
        var bodies = EndpointDanhMuc.bodies();
        TreeSet<String> thieu = new TreeSet<>(EndpointDanhMuc.ghi());
        thieu.removeAll(bodies.keySet());
        TreeSet<String> thua = new TreeSet<>(bodies.keySet());
        thua.removeAll(EndpointDanhMuc.ghi());
        assertThat(thieu).as("endpoint ghi chưa có dòng trong tach-to-chuc/bodies.txt").isEmpty();
        assertThat(thua).as("dòng bodies.txt không còn endpoint ghi").isEmpty();
    }
}
