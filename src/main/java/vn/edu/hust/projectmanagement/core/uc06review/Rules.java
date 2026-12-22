package vn.edu.hust.projectmanagement.core.uc06review;

import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

// Same helpers and HTTP codes as ProjectManagementBackend Rules. Replace with core/shared once it exists.
final class Rules {
  private Rules() {}

  static String id() {
    return UUID.randomUUID().toString();
  }

  static Instant now() {
    return Instant.now();
  }

  static void allow(boolean ok) {
    if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Không có quyền");
  }

  static void check(boolean ok, String message) {
    if (!ok) throw new ResponseStatusException(HttpStatus.CONFLICT, message);
  }

  static <T> T need(T x) {
    if (x == null || x instanceof String s && s.isBlank())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu dữ liệu");
    return x;
  }

  static <T> T found(T x) {
    if (x == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    return x;
  }

  static double round(double x) {
    return Math.round(x * 100.0) / 100.0;
  }

  /** from <= at < to */
  static boolean in(Instant at, Instant from, Instant to) {
    return !at.isBefore(from) && at.isBefore(to);
  }
}
