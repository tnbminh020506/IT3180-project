package vn.edu.hust.projectmanagement.core.uc04work;

import java.util.List;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;

public interface ITaskRepository {
  Task findById(String id);

  Task writable(String id, int version);

  Project project(Task t);

  List<Task> findByProject(String p);

  List<Task> findByMember(String p, String member);

  List<Task> findAvailableTasks(String p);

  TaskAssignment current(String id);

  Task save(Task t, int version);

  void savePlan(TaskPlan plan);

  void delete(Task t);
}
