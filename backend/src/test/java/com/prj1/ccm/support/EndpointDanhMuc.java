package com.prj1.ccm.support;

import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;

/** Danh mục endpoint khai báo tại src/test/resources/tach-to-chuc/endpoints.txt ("METHOD mẫu" hoặc "MIEN METHOD mẫu"). */
public final class EndpointDanhMuc {
    private static final Path FILE = Path.of("src/test/resources/tach-to-chuc/endpoints.txt");

    private EndpointDanhMuc() {
    }

    /** Mọi handler /api thật sự có trong ứng dụng, dạng "METHOD mẫu". */
    public static TreeSet<String> handlerThat(RequestMappingHandlerMapping mapping) {
        TreeSet<String> r = new TreeSet<>();
        for (RequestMappingInfo info : mapping.getHandlerMethods().keySet()) {
            var methods = info.getMethodsCondition().getMethods();
            for (String p : info.getPathPatternsCondition().getPatternValues()) {
                if (!p.startsWith("/api/")) continue;
                if (methods.isEmpty()) r.add("GET " + p);
                methods.forEach(m -> r.add(m.name() + " " + p));
            }
        }
        return r;
    }

    public static List<String> dong() {
        try {
            return Files.readAllLines(FILE).stream().map(String::strip).filter(s -> !s.isEmpty() && !s.startsWith("#")).toList();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Endpoint nghiệp vụ khai báo (đem ra quét). */
    public static List<String> nghiepVu() {
        return dong().stream().filter(s -> !s.startsWith("MIEN ") && !s.startsWith("TAIKHOAN ")).toList();
    }

    /** Endpoint mức tài khoản (spec §2): token chưa chọn tổ chức cũng gọi được. */
    public static List<String> taiKhoan() {
        return dong().stream().filter(s -> s.startsWith("TAIKHOAN ")).map(s -> s.substring(9)).toList();
    }

    public static List<String> mien() {
        return dong().stream().filter(s -> s.startsWith("MIEN ")).map(s -> s.substring(5)).toList();
    }
}
