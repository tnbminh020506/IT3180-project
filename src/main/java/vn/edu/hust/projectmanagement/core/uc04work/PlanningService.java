package vn.edu.hust.projectmanagement.core.uc04work;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import java.time.Instant;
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
public class PlanningService {
  private final Db db;
  private final ITaskRepository tasks;
  private final IReportRepository reports;
  private final Identity actor;
  private final IProjectAccessReader access;
  private final IMilestoneReader milestones;

  public PlanningService(
      Db db,
      ITaskRepository tasks,
      IReportRepository reports,
      Identity actor,
      IProjectAccessReader access,
      IMilestoneReader milestones) {
    this.db = db;
    this.tasks = tasks;
    this.reports = reports;
    this.actor = actor;
    this.access = access;
    this.milestones = milestones;
  }

  public record Info(String title, int week, String position, Instant deadline) {}

  private String leader(String p) {
    var user = actor.user();
    allow(access.isTeamLeader(p, user));
    return access.member(p, user).id;
  }

  public Task create(String p, Info info) {
    var project = db.lock(Project.class, p);
    project.active();
    var plan = new TaskPlan();
    plan.planWeek(p, leader(p));
    tasks.savePlan(plan);
    var t = new Task();
    t.planId = plan.id;
    t.reportedStatus = "NOT_STARTED";
    t.approvalStatus = "OPEN";
    update(t, project, info);
    return db.add(t);
  }

  private void update(Task t, Project p, Info info) {
    db.get(TaskPlan.class, t.planId).validateDeadline(info.deadline, milestones.get(p));
    t.updatePlan(info.title, info.week, info.position, info.deadline);
  }

  public Task edit(String id, int v, Info info) {
    var t = tasks.writable(id, v);
    var p = tasks.project(t);
    leader(p.id);
    update(t, p, info);
    return tasks.save(t, v);
  }

  public List<Task> viewPlan(String p) {
    var u = actor.user();
    allow(access.isInstructor(p, u) || access.isMember(p, u));
    return tasks.findByProject(p);
  }

  public void handleDeletionRequest(String id, int v) {
    var t = tasks.writable(id, v);
    leader(tasks.project(t).id);
    check(!reports.existsByTask(id), "Đã có báo cáo");
    tasks.delete(t);
  }
}
