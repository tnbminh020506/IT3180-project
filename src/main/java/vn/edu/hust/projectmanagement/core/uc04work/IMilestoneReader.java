package vn.edu.hust.projectmanagement.core.uc04work;

import java.time.Instant;
import vn.edu.hust.projectmanagement.core.uc03topic.Project;

public interface IMilestoneReader {
  Instant get(Project p);
}
