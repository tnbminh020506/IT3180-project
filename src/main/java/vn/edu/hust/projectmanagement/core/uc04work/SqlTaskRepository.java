package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;

@Profile("!demo")
@Repository
public class SqlTaskRepository implements ITaskRepository {
  private final Db db;
  private final jakarta.persistence.EntityManager em;

  public SqlTaskRepository(Db db, jakarta.persistence.EntityManager em) {
    this.db = db;
    this.em = em;
  }

  public Task findById(String id) {
    return db.get(Task.class, id);
  }

  public Project project(Task t) {
    return db.get(Project.class, db.get(TaskPlan.class, t.planId).projectId);
  }

  public Task writable(String id, int version) {
    var t = findById(id);
    db.lock(Project.class, project(t).id).active();
    t = db.lock(Task.class, id);
    check(t.version == version && !t.isCompleted(), "Nhiệm vụ đã thay đổi hoặc đã duyệt");
    return t;
  }

  public List<Task> findByProject(String p) {
    return db.list(
        Task.class,
        "planId in(select a.id from RowTaskPlan a where a.projectId=?1) order by week,id",
        p);
  }

  public List<Task> findByMember(String p, String m) {
    return findByProject(p).stream()
        .filter(
            t -> {
              var a = current(t.id);
              return a != null && a.memberId.equals(m);
            })
        .toList();
  }

  public List<Task> findAvailableTasks(String p) {
    return findByProject(p).stream()
        .filter(t -> current(t.id) == null && !t.isCompleted())
        .toList();
  }

  public TaskAssignment current(String id) {
    return db.one(TaskAssignment.class, "taskId=?1 and finishedAt is null", id);
  }

  public Task save(Task t, int version) {
    // Assignment-only changes must invalidate stale clients too.
    db.flush();
    if (t.version == version) {
      em.lock(t, jakarta.persistence.LockModeType.PESSIMISTIC_FORCE_INCREMENT);
      db.flush();
    }
    return t;
  }

  public void savePlan(TaskPlan plan) {
    db.add(plan);
  }

  public void delete(Task t) {
    db.list(TaskAssignment.class, "taskId=?1", t.id).forEach(db::remove);
    db.flush();
    db.remove(t);
  }
}
