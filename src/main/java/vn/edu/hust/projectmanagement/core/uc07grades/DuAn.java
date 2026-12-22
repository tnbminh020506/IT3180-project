package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;

public record DuAn(Project project) {
  public void ketThuc(Instant at) {
    project.finish(at);
  }
}
