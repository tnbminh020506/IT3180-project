package vn.edu.hust.projectmanagement.core.uc02formation;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import vn.edu.hust.projectmanagement.core.shared.Db;

@Profile("!demo")
@Repository
public class SqlRegistrationRepository implements IRegistrationRepository {
  private final Db db;

  public SqlRegistrationRepository(Db db) {
    this.db = db;
  }

  public ParticipationRegistration findByStudent(String r, String s) {
    return db.one(ParticipationRegistration.class, "roundId=?1 and studentId=?2", r, s);
  }

  public List<ParticipationRegistration> findByRound(String r) {
    return db.list(ParticipationRegistration.class, "roundId=?1 order by id", r);
  }

  public void save(ParticipationRegistration x) {
    db.add(x);
  }

  public TeamApplication saveApplication(TeamApplication a) {
    return db.add(a);
  }

  public TeamApplication findApplication(String id) {
    return db.get(TeamApplication.class, id);
  }
}
