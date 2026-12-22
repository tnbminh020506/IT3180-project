package vn.edu.hust.projectmanagement.core.uc04work;

import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class ProjectTaskQuery implements IProjectTaskReader {
  private final ITaskRepository tasks;

  public ProjectTaskQuery(ITaskRepository tasks) {
    this.tasks = tasks;
  }

  public List<Task> read(String p, Instant at) {
    return tasks.findByProject(p);
  }
}
