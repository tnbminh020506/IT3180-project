package vn.edu.hust.projectmanagement.core.uc04work;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.uc05progress.ProgressUpdate;

@Profile("!demo")
@Repository
public class SqlReportRepository implements IReportRepository {
  private final Db db;

  public SqlReportRepository(Db db) {
    this.db = db;
  }

  public TaskReport get(String id) {
    return db.get(TaskReport.class, id);
  }

  public TaskReport save(TaskReport t) {
    return db.add(t);
  }

  public boolean existsByTask(String id) {
    return !findByTask(id).isEmpty() || db.one(ProgressUpdate.class, "taskId=?1", id) != null;
  }

  public List<TaskReport> findByTask(String id) {
    return db.list(TaskReport.class, "taskId=?1", id);
  }
}
