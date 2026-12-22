package vn.edu.hust.projectmanagement.core.shared;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

/** Isolated local fixture only. Never enable this profile for a shared deployment. */
@Profile("local-ui & !demo")
@RestController
@RequestMapping("/api/local")
public class LocalUiController implements ApplicationRunner {
  private final JdbcTemplate sql;
  private static final Map<String, String> ACCOUNTS =
      Map.of(
          "ql", "ThS. Phạm Thu Hà",
          "gv", "TS. Lê Minh Cường",
          "an", "Nguyễn Văn An",
          "binh", "Trần Thị Bình",
          "mai", "Lê Thị Mai",
          "huy", "Phạm Quốc Huy");

  LocalUiController(JdbcTemplate sql) {
    this.sql = sql;
  }

  private void isolated() {
    allow("teammatch_ui".equals(sql.queryForObject("select current_database()", String.class)));
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    isolated();
    if (sql.queryForObject("select count(*) from tm_user", Integer.class) != 0) return;
    ACCOUNTS.forEach(
        (id, name) -> sql.update("insert into tm_user values(?,?,?)", id, name, id + "@example.test"));
    sql.update(
        "insert into tm_course values('IT3180','Nhập môn Công nghệ phần mềm','ql','gv','{}','SE')");
    for (var id : java.util.List.of("an", "binh", "mai", "huy")) {
      sql.update("insert into tm_student values(?,?,'CNTT')", id, id);
      sql.update("insert into tm_enrollment values(?,'IT3180',?)", id, id);
      sql.update("insert into tm_grade_source values(?,'IT3040','20261',8,3)", id);
    }
  }

  private void local(HttpServletRequest request) {
    isolated();
    String addr = request.getRemoteAddr();
    boolean ok = "127.0.0.1".equals(addr) || "0:0:0:0:0:0:0:1".equals(addr);
    if (!ok && "true".equalsIgnoreCase(System.getenv("TEAMMATCH_LOCAL_DOCKER"))) {
      try {
        var ip = java.net.InetAddress.getByName(addr);
        ok = ip.isLoopbackAddress() || ip.isSiteLocalAddress();
      } catch (java.net.UnknownHostException ignored) {
      }
    }
    allow(ok);
  }

  @GetMapping("/accounts")
  public Object accounts(HttpServletRequest request) {
    local(request);
    return ACCOUNTS;
  }

  @PostMapping("/session/{id}")
  @Transactional
  public Object login(
      @PathVariable String id,
      HttpServletRequest request,
      @RequestHeader("X-TeamMatch-Local") String flag) {
    local(request);
    allow("1".equals(flag) && ACCOUNTS.containsKey(id));
    var token = UUID.randomUUID().toString();
    sql.update("delete from tm_access_token where user_id=? and expires_at<=now()", id);
    sql.update(
        """
        insert into tm_access_token values(encode(sha256(convert_to(?, 'UTF8')), 'hex'),?,now()+interval '4 hours')
        """,
        token,
        id);
    return Map.of("token", token);
  }
}
