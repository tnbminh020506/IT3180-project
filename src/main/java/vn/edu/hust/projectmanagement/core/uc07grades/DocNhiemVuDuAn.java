package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import java.util.List;
import vn.edu.hust.projectmanagement.core.uc04work.Task;

public interface DocNhiemVuDuAn {
  List<Task> doc(String p, Instant at);
}
