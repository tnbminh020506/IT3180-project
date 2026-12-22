package vn.edu.hust.projectmanagement.core.uc05progress;

import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.allow;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.now;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.TaskState;

@Service
@Transactional
public class CompletionApprovalService {
  private final IProgressRepository repo;
  private final ITaskProgressPort tasks;
  private final IProjectAccessReader access;

  public CompletionApprovalService(
      IProgressRepository repo, ITaskProgressPort tasks, IProjectAccessReader access) {
    this.repo = repo;
    this.tasks = tasks;
    this.access = access;
  }

  /**
   * The team leader approves the latest DONE update. As in ProjectManagementBackend, the leader may
   * also approve a task assigned to themselves.
   */
  public TaskState approve(String id, int version, String update) {
    var t = tasks.writable(id, version);
    var m = access.member(t.projectId());
    allow(m != null && access.isTeamLeader(t.projectId(), m));
    var history = repo.updates(id);
    TaskProgress.checkApprovable(t, update, history.isEmpty() ? null : history.getFirst().id);
    var a = new CompletionApproval();
    a.updateId = update;
    a.leaderId = m;
    a.at = now();
    repo.addApproval(a);
    return tasks.save(id, version, t.reportedStatus(), TaskProgress.APPROVED);
  }
}
