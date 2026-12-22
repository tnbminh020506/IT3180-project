package vn.edu.hust.projectmanagement.core.uc04work;

import java.time.Instant;
import java.util.List;

public interface IProjectTaskReader {
  List<Task> read(String project, Instant at);
}
