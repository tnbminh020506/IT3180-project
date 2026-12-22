package vn.edu.hust.projectmanagement.core.uc02formation;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import vn.edu.hust.projectmanagement.core.shared.Db;

@Profile("!demo")
@Repository
public class SqlTeamRepository implements ITeamRepository {
  private final Db db;

  public SqlTeamRepository(Db db) {
    this.db = db;
  }

  public void save(TeamPlan p, List<ProjectTeam> teams) {
    teams.forEach(db::add);
    p.finalizeTeams();
    db.flush();
  }

  public TeamPlan findPlan(String id) {
    return db.get(TeamPlan.class, id);
  }

  public List<TeamAllocation> allocations(String id) {
    return db.list(TeamAllocation.class, "planId=?1 order by registrationId", id);
  }

  public void saveDraft(TeamPlan p, List<TeamAllocation> rows) {
    var old = db.one(TeamPlan.class, "roundId=?1 and status='DRAFT'", p.roundId);
    if (old != null) {
      allocations(old.id).forEach(db::remove);
      db.flush();
      db.remove(old);
      db.flush();
    }
    db.add(p);
    rows.forEach(db::add);
  }

  public void saveCriteria(TeamFormationRound r, int size) {
    check(size >= 2, "Quy mô nhóm phải từ hai");
    r.criteria = json(Map.of("size", size));
  }
}
