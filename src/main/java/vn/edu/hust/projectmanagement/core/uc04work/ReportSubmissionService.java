package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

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
public class ReportSubmissionService {
  private final Db db;
  private final ITaskRepository tasks;
  private final IReportRepository reports;
  private final Identity actor;
  private final IProjectAccessReader access;

  public ReportSubmissionService(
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

  public record Submission(String content, String hash, String message) {}

  private void evidence(TaskReport report, Submission item) {
    var c = new CommitEvidence();
    c.taskId = report.taskId;
    c.reportId = report.id;
    c.commitHash = need(item.hash);
    check(
        c.compareWith(report.taskId)
            && c.hasTaskId(item.message)
            && c.commitHash.matches("[a-fA-F0-9]{7,64}"),
        "Commit thiếu mã nhiệm vụ hoặc sai hash");
    db.add(c);
  }

  public TaskReport submit(String task, Submission item) {
    var t = tasks.findById(task);
    var p = db.lock(Project.class, tasks.project(t).id);
    p.active();
    var m = access.member(p.id, actor.user());
    allow(found(tasks.current(task)).canUpdate(m.id));
    var r = new TaskReport();
    r.submit(task, m.id, item.content);
    reports.save(r);
    evidence(r, item);
    return r;
  }

  public TaskReport edit(String id, Submission item) {
    var r = reports.get(id);
    var p = db.lock(Project.class, tasks.project(tasks.findById(r.taskId)).id);
    p.active();
    r = db.lock(TaskReport.class, id);
    r.edit(access.member(p.id, actor.user()).id, item.content);
    evidence(r, item);
    return r;
  }
}
