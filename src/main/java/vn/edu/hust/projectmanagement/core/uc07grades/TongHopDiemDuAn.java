package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import vn.edu.hust.projectmanagement.core.uc06review.ReviewResult;

@Profile("!demo")
@Component
public class TongHopDiemDuAn {
  private final ChinhSachTinhDiem policy;

  public TongHopDiemDuAn(ChinhSachTinhDiem policy) {
    this.policy = policy;
  }

  public void kiemTraDuLieu(AnhChupNguonDiem s) {
    check(!s.coThieuDuLieu(), "Thiếu nhiệm vụ hoặc bản chốt đánh giá");
    check(policy.hopLe(s.teamWeight()), "Sai trọng số");
  }

  public AnhChupNguonDiem chotNguon(AnhChupNguonDiem s) {
    kiemTraDuLieu(s);
    return s;
  }

  public double tinhDiem(AnhChupNguonDiem s, ReviewResult r) {
    return policy.tinh(round(10 * s.progress().approvedRatio()), r.aggregateScore, s.teamWeight());
  }
}
