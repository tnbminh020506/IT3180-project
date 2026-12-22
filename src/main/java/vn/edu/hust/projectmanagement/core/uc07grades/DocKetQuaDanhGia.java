package vn.edu.hust.projectmanagement.core;

import java.time.Instant;
import java.util.List;

public interface DocKetQuaDanhGia {
  List<ReviewResult> doc(String p, Instant at);
}
