package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import java.util.List;
import vn.edu.hust.projectmanagement.core.uc06review.ReviewResult;

public interface DocKetQuaDanhGia {
  List<ReviewResult> doc(String p, Instant at);
}
