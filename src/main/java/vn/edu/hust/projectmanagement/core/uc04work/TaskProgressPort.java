package vn.edu.hust.projectmanagement.core.uc04work;

import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort;

@Profile("!demo")
@Component
public class TaskProgressPort implements ITaskProgressPort {
  private final ITaskRepository tasks;
  private final Db db;

  public TaskProgressPort(ITaskRepository tasks, Db db) {
    this.tasks = tasks;
    this.db = db;
  }

  private TaskState state(Task t, String projectId) {
    return new TaskState(
        t.id, projectId, t.title, t.deadline, t.version, t.reportedStatus, t.approvalStatus);
  }

  @Override
  public TaskState find(String taskId) {
    var t = db.em.find(Task.class, taskId);
    return t == null ? null : state(t, tasks.project(t).id);
  }

  @Override
  public TaskState writable(String taskId, int version) {
    var t = tasks.writable(taskId, version);
    return state(t, tasks.project(t).id);
  }

  @Override
  public Assignment current(String taskId) {
    var a = tasks.current(taskId);
    return a == null ? null : new Assignment(a.memberId, a.acceptedAt, a.finishedAt);
  }

  @Override
  public List<TaskState> byProject(String project) {
    return tasks.findByProject(project).stream().map(t -> state(t, project)).toList();
  }

  @Override
  public List<TaskState> byMember(String project, String member) {
    return tasks.findByMember(project, member).stream().map(t -> state(t, project)).toList();
  }

  @Override
  public TaskState save(
      String taskId, int version, String reportedStatus, String approvalStatus) {
    var t = tasks.writable(taskId, version);
    t.reportedStatus = reportedStatus;
    t.approvalStatus = approvalStatus;
    var saved = tasks.save(t, version);
    return state(saved, tasks.project(saved).id);
  }
}
