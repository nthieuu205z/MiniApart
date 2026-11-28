package com.prj1.ccm.tochuc;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ToChucSlugTest {
    @Test
    void slug_boDauTiengViet_vaGiuToiDa40KyTu() {
        assertThat(ToChucService.slug("Nhà trọ Đồng Xanh!")).isEqualTo("nha-tro-dong-xanh");
        assertThat(ToChucService.slug("!!!")).isEqualTo("to-chuc");
        assertThat(ToChucService.slug("a".repeat(100))).hasSize(40);
    }
}
