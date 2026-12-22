package vn.edu.hust.projectmanagement.core;

import java.time.Instant;

public record DuAn(Project project) {
  public void ketThuc(Instant at) {
    project.finish(at);
  }
}
