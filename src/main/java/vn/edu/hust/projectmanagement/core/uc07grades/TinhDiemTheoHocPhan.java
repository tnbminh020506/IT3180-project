package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Profile("!demo")
@Component
public class TinhDiemTheoHocPhan implements ChinhSachTinhDiem {
  static double demo(double progress, double teamwork, double peer) {
    return round(0.4 * progress + 0.3 * teamwork + 0.3 * peer);
  }

  public boolean hopLe(double weight) {
    return weight >= 0 && weight <= 1;
  }

  public double tinh(double common, Double peer, double weight) {
    check(hopLe(weight), "Sai trọng số");
    return peer == null ? common : round(common * weight + peer * (1 - weight));
  }
}
