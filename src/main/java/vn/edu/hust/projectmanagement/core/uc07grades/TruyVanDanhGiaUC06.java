package vn.edu.hust.projectmanagement.core.uc07grades;

import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc06review.IReviewResultReader;
import vn.edu.hust.projectmanagement.core.uc06review.ReviewResult;

@Profile("!demo")
@Component
public class TruyVanDanhGiaUC06 implements DocKetQuaDanhGia {
  private final IReviewResultReader source;

  public TruyVanDanhGiaUC06(IReviewResultReader source) {
    this.source = source;
  }

  public List<ReviewResult> doc(String p, Instant at) {
    return source.readFinal(p, at);
  }
}
