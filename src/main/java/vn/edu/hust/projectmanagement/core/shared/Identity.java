package vn.edu.hust.projectmanagement.core.shared;

import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Profile("!demo")
@Component
public class Identity {
  final jakarta.servlet.http.HttpServletRequest request;
  final JdbcTemplate sql;

  public Identity(jakarta.servlet.http.HttpServletRequest request, JdbcTemplate sql) {
    this.request = request;
    this.sql = sql;
  }

  public String user() {
    Object cached = request.getAttribute(Identity.class.getName());
    if (cached instanceof String id) return id;
    String h = request.getHeader("Authorization");
    if (h == null || !h.startsWith("Bearer ") || h.length() < 39)
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
    String authenticated =
        sql
            .queryForList(
                "select user_id from tm_access_token where token_hash=encode(sha256(convert_to(?,"
                    + " 'UTF8')), 'hex') and expires_at>now()",
                String.class,
                h.substring(7))
            .stream()
            .findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    request.setAttribute(Identity.class.getName(), authenticated);
    return authenticated;
  }

  public String student() {
    return sql
        .queryForList("select id from tm_student where user_id=?", String.class, user())
        .stream()
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN));
  }
}
