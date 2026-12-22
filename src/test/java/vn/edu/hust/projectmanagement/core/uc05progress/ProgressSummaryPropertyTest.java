package vn.edu.hust.projectmanagement.core.uc05progress;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Random;
import org.junit.jupiter.api.Test;
import vn.edu.hust.projectmanagement.core.uc05progress.ITaskProgressPort.TaskState;

/** Bounds from plan section 4 (UC05 3-4), checked on random task sets. */
class ProgressSummaryPropertyTest {
  @Test
  void boundsAndOverdueMonotonicity() {
    var rnd = new Random(20261222);
    var base = Instant.parse("2027-01-01T00:00:00Z");
    for (int run = 0; run < 2000; run++) {
      var tasks = new ArrayList<TaskState>();
      for (int i = rnd.nextInt(16); i > 0; i--) {
        var approval = new String[] {"OPEN", "PENDING", "APPROVED"}[rnd.nextInt(3)];
        tasks.add(new TaskState("t" + i, "p", "t", base.plusSeconds(rnd.nextInt(100)), 0, "DONE", approval));
      }
      int previous = -1;
      for (int at = 0; at <= 101; at += 1 + rnd.nextInt(10)) {
        var s = ProgressSummary.fromTasks(tasks, base.plusSeconds(at));
        assertTrue(s.completed() >= 0 && s.completed() <= s.total());
        assertTrue(s.overdue().size() <= s.total() - s.completed());
        assertTrue(s.overdue().stream().noneMatch(TaskProgress::isCompleted));
        assertTrue(s.approvedRatio() >= 0 && s.approvedRatio() <= 1);
        assertTrue(s.overdue().size() >= previous);
        previous = s.overdue().size();
      }
    }
  }
}
