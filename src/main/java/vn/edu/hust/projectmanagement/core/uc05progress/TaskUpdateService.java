package vn.edu.hust.projectmanagement.core.uc05progress;

import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.allow;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.now;

import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class TaskUpdateService {
  private final IProgressRepository repo;
  private final ITaskProgressPort tasks;
  private final IProjectAccessReader access;

  public TaskUpdateService(
      IProgressRepository repo, ITaskProgressPort tasks, IProjectAccessReader access) {
    this.repo = repo;
    this.tasks = tasks;
    this.access = access;
  }

  public record Update(String status, String note, String result, Double percentage) {}

  /** Only the accepted, still active assignee may record progress. DONE waits for approval. */
  public Map<String, Object> record(String id, int version, Update data) {
    var t = tasks.writable(id, version);
    var m = access.member(t.projectId());
    var a = tasks.current(id);
    allow(m != null && a != null && a.canUpdate(m));
    var u = new ProgressUpdate();
    u.taskId = id;
    u.updatedBy = m;
    u.reportedStatus = data.status();
    u.percentage = data.percentage();
    u.note = data.note();
    u.result = data.result();
    u.at = now();
    TaskProgress.validate(u);
    repo.addUpdate(u);
    var saved = tasks.save(id, version, u.reportedStatus, TaskProgress.approvalAfter(u.reportedStatus));
    return Map.of("task", saved, "update", u);
  }
}
