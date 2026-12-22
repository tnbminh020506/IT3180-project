package vn.edu.hust.projectmanagement.core.uc05progress;

import java.time.Instant;
import java.util.List;

/**
 * What UC05 needs from UC04, which owns tm_task and tm_task_assignment. UC04 implements it.
 *
 * <p>writable must lock the task, require an active project, the given version and a task that is
 * not APPROVED (409 otherwise). save must write both statuses with optimistic locking on version
 * and return the task with its new version.
 */
public interface ITaskProgressPort {
  record TaskState(
      String id,
      String projectId,
      String title,
      Instant deadline,
      int version,
      String reportedStatus,
      String approvalStatus) {}

  record Assignment(String memberId, Instant acceptedAt, Instant finishedAt) {
    public boolean canUpdate(String member) {
      return finishedAt == null && acceptedAt != null && memberId.equals(member);
    }
  }

  TaskState find(String taskId);

  TaskState writable(String taskId, int version);

  /** The assignment with finished_at null, or null. */
  Assignment current(String taskId);

  List<TaskState> byProject(String project);

  /** Tasks whose current assignment belongs to the member. */
  List<TaskState> byMember(String project, String member);

  TaskState save(String taskId, int version, String reportedStatus, String approvalStatus);
}
