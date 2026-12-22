package vn.edu.hust.projectmanagement.core.uc04work;

import java.util.List;

public interface IReportRepository {
  TaskReport get(String id);

  TaskReport save(TaskReport report);

  boolean existsByTask(String task);

  List<TaskReport> findByTask(String task);
}
