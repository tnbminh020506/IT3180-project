package vn.edu.hust.projectmanagement.core.shared;

import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

public class Rules {
  public static final ObjectMapper JSON = new ObjectMapper();

  public static String json(Object x) {
    return JSON.writeValueAsString(x);
  }

  public static String id() {
    return UUID.randomUUID().toString();
  }

  public static Instant now() {
    return Instant.now();
  }

  public static void allow(boolean ok) {
    if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Không có quyền");
  }

  public static void check(boolean ok, String message) {
    if (!ok) throw new ResponseStatusException(HttpStatus.CONFLICT, message);
  }

  public static <T> T need(T x) {
    if (x == null || x instanceof String s && s.isBlank())
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Thiếu dữ liệu");
    return x;
  }

  public static <T> T found(T x) {
    if (x == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    return x;
  }

  public static double round(double x) {
    return Math.round(x * 100.0) / 100.0;
  }

  public static boolean in(Instant at, Instant from, Instant to) {
    return !at.isBefore(from) && at.isBefore(to);
  }
}
