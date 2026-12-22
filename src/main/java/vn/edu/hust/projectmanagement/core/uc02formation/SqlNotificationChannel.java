package vn.edu.hust.projectmanagement.core.uc02formation;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import vn.edu.hust.projectmanagement.core.shared.Db;

@Profile("!demo")
@Repository
public class SqlNotificationChannel implements INotificationChannel {
  private final Db db;
  private final JdbcTemplate jdbc;

  public SqlNotificationChannel(Db db, JdbcTemplate jdbc) {
    this.db = db;
    this.jdbc = jdbc;
  }

  public void notifyResults(TeamPlan plan, List<TeamAllocation> rows) {
    for (var row : rows) {
      var reg = db.get(ParticipationRegistration.class, row.registrationId);
      String msg =
          row.awaitingMatching()
              ? "WAITING"
              : db.get(TeamApplication.class, reg.applicationId).senderId == null
                  ? "CONFIRM_TOPIC"
                  : "ASSIGNED";
      jdbc.update(
          "insert into tm_notification(plan_id,student_id,message) values(?,?,?)",
          plan.id,
          reg.studentId,
          msg);
    }
  }
}
