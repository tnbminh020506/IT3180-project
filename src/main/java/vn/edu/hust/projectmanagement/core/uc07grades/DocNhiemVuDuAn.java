package vn.edu.hust.projectmanagement.core;

import java.time.Instant;
import java.util.List;

public interface DocNhiemVuDuAn {
  List<Task> doc(String p, Instant at);
}
