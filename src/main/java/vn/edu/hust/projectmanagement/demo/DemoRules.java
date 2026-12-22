package vn.edu.hust.projectmanagement.demo;

import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class DemoRules {
    static final String TEACHER = "teacher", MANAGER = "manager";
    static final Set<String> ROSTER = Set.of("s1", "s2", "s3", "s4", "s5", "s6");

    static void allow(boolean ok) {
        if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Không có quyền");
    }

    static void check(boolean ok, String reason) {
        if (!ok) throw new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }

    static <T> T required(T value) {
        if (value == null || value instanceof String s && s.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu dữ liệu");
        return value;
    }

    static <T> T lookup(Map<String,T> map, String id) {
        T value = map.get(required(id));
        if (value == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, id);
        return value;
    }

    static String id() { return UUID.randomUUID().toString(); }
}
