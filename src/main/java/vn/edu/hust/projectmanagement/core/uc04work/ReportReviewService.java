package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.IProjectAccessReader;
import vn.edu.hust.projectmanagement.core.shared.Identity;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;

@Profile("!demo")
@Service
@Transactional
public class ReportReviewService {
  private final Db db;
  private final ITaskRepository tasks;
  private final IReportRepository reports;
  private final Identity actor;
  private final IProjectAccessReader access;

  public ReportReviewService(
      Db db,
      ITaskRepository tasks,
      IReportRepository reports,
      Identity actor,
      IProjectAccessReader access) {
    this.db = db;
    this.tasks = tasks;
    this.reports = reports;
    this.actor = actor;
    this.access = access;
  }

  String project(String task) {
    return tasks.project(tasks.findById(task)).id;
  }

  public List<TaskReport> viewReport(String task) {
    String p = project(task);
    var u = actor.user();
    allow(access.isMember(p, u) || access.isInstructor(p, u));
    return reports.findByTask(task);
  }

  public List<ReportComment> getComments(String id) {
    viewReport(reports.get(id).taskId);
    return db.list(ReportComment.class, "reportId=?1 order by at", id);
  }

  private TaskReport writable(String id) {
    var r = reports.get(id);
    String p = project(r.taskId);
    access.staff(p, actor.user());
    db.lock(Project.class, p).active();
    return db.lock(TaskReport.class, id);
  }

  public ReportComment comment(String id, String text) {
    return db.add(writable(id).addComment(actor.user(), text));
  }

  public TaskReport approve(String id, boolean decision) {
    var r = writable(id);
    allow(access.isTeamLeader(project(r.taskId), actor.user()));
    r.recordDecision(decision);
    return r;
  }
}
