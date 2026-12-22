package vn.edu.hust.projectmanagement.core.uc05progress;

import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.check;
import static vn.edu.hust.projectmanagement.core.uc05progress.Rules.need;

import java.time.Instant;
import java.util.Set;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.TaskState;

/** Status rules that ProjectManagementBackend kept on Task; UC05 owns them, UC04 stores them. */
final class TaskProgress {
  static final String PENDING = "PENDING";
  static final String APPROVED = "APPROVED";
  private static final Set<String> STATUSES = Set.of("NOT_STARTED", "IN_PROGRESS", "DONE");

  private TaskProgress() {}

  static void validate(ProgressUpdate u) {
    check(STATUSES.contains(need(u.reportedStatus)), "Sai trạng thái");
    check(
        u.percentage == null || u.percentage >= 0 && u.percentage <= 100, "Sai phần trăm");
  }

  static String approvalAfter(String reportedStatus) {
    return "DONE".equals(reportedStatus) ? PENDING : "OPEN";
  }

  static void checkApprovable(TaskState t, String update, String latest) {
    check(
        PENDING.equals(t.approvalStatus()) && need(update).equals(latest),
        "Chưa hoàn thành hoặc sai bản");
  }

  static boolean isCompleted(TaskState t) {
    return APPROVED.equals(t.approvalStatus());
  }

  static boolean isOverdue(TaskState t, Instant at) {
    return !isCompleted(t) && t.deadline().isBefore(at);
  }
}
