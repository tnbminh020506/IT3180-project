package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import vn.edu.hust.projectmanagement.core.uc05progress.ProgressSummary;

public interface DocTienDoDuAn {
  ProgressSummary doc(String p, Instant at);
}
