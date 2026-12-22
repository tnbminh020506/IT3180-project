package vn.edu.hust.projectmanagement.core;

import java.time.Instant;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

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
