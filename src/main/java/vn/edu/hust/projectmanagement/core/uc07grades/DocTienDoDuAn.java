package vn.edu.hust.projectmanagement.core;

import java.time.Instant;

public interface DocTienDoDuAn {
  ProgressSummary doc(String p, Instant at);
}
