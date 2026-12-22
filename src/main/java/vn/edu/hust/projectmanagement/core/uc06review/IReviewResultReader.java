package vn.edu.hust.projectmanagement.core.uc06review;

import java.time.Instant;
import java.util.List;

/** Read by UC07: the confirmed result of each member (tm_final_review) at a point in time. */
public interface IReviewResultReader {
  List<ReviewResult> readFinal(String project, Instant at);
}
