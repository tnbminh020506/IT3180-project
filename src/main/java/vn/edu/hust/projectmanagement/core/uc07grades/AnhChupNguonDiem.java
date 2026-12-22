package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import vn.edu.hust.projectmanagement.core.uc04work.Task;
import vn.edu.hust.projectmanagement.core.uc05progress.ProgressSummary;
import vn.edu.hust.projectmanagement.core.uc06review.ReviewResult;

public record AnhChupNguonDiem(
    Instant at,
    List<Task> tasks,
    ProgressSummary progress,
    List<ReviewResult> reviews,
    Set<String> members,
    double teamWeight) {
  public boolean coThieuDuLieu() {
    return tasks.isEmpty()
        || members.isEmpty()
        || reviews.size() != members.size()
        || !members.equals(reviews.stream().map(r -> r.memberId).collect(Collectors.toSet()));
  }
}
