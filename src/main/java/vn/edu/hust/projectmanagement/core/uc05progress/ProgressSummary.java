package vn.edu.hust.projectmanagement.core.uc05progress;

import java.time.Instant;
import java.util.List;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.TaskState;

public record ProgressSummary(int total, int completed, List<TaskState> overdue) {
  public static ProgressSummary fromTasks(List<TaskState> items, Instant at) {
    return new ProgressSummary(
        items.size(),
        (int) items.stream().filter(TaskProgress::isCompleted).count(),
        items.stream().filter(t -> TaskProgress.isOverdue(t, at)).toList());
  }

  public double approvedRatio() {
    return total == 0 ? 0 : (double) completed / total;
  }
}
