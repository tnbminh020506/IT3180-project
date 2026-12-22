package vn.edu.hust.projectmanagement.core.uc05progress;

import java.time.Instant;

/** Read by UC07 when it captures grade sources. */
public interface IProjectProgressReader {
  ProgressSummary read(String project, Instant at);
}
