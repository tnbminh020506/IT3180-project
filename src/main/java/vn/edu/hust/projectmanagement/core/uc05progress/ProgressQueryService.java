package vn.edu.hust.projectmanagement.core.uc05progress;

import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.allow;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.found;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.now;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.TaskState;

@Service
@Transactional(readOnly = true)
public class ProgressQueryService implements IProjectProgressReader {
  private final IProgressRepository repo;
  private final ITaskProgressPort tasks;
  private final IProjectAccessReader access;

  public ProgressQueryService(
      IProgressRepository repo, ITaskProgressPort tasks, IProjectAccessReader access) {
    this.repo = repo;
    this.tasks = tasks;
    this.access = access;
  }

  public ProgressSummary read(String project, Instant at) {
    return ProgressSummary.fromTasks(tasks.byProject(project), at);
  }

  /** Progress, overdue tasks and instructor comments: team members, instructor and manager. */
  public Map<String, Object> view(String p) {
    allow(access.member(p) != null || access.isInstructor(p) || access.isManager(p));
    return Map.of("summary", read(p, now()), "comments", repo.comments(p));
  }

  public List<TaskState> myTasks(String p) {
    var m = access.member(p);
    allow(m != null);
    return tasks.byMember(p, m);
  }

  public List<Map<String, Object>> pendingApprovals(String p) {
    var m = access.member(p);
    allow(m != null && access.isTeamLeader(p, m));
    return tasks.byProject(p).stream()
        .filter(t -> TaskProgress.PENDING.equals(t.approvalStatus()))
        .map(t -> Map.<String, Object>of("task", t, "latest", repo.updates(t.id()).getFirst()))
        .toList();
  }

  public Map<String, Object> history(String id) {
    var t = found(tasks.find(id));
    allow(access.member(t.projectId()) != null || access.isInstructor(t.projectId()));
    var out = new HashMap<String, Object>();
    out.put("task", t);
    out.put("assignment", tasks.current(id)); // may be null
    out.put("updates", repo.updates(id).reversed());
    return out;
  }
}
