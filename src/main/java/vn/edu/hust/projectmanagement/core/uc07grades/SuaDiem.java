package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.hust.projectmanagement.core.shared.Db;
import vn.edu.hust.projectmanagement.core.shared.Identity;

@Profile("!demo")
@Service
@Transactional
public class SuaDiem {
  private final Db db;
  private final Identity actor;
  private final DocBangDiem reports;
  private final ChinhSachTinhDiem policy;
  private final jakarta.persistence.EntityManager em;

  public SuaDiem(
      Db db,
      Identity actor,
      DocBangDiem reports,
      ChinhSachTinhDiem policy,
      jakarta.persistence.EntityManager em) {
    this.db = db;
    this.actor = actor;
    this.reports = reports;
    this.policy = policy;
    this.em = em;
  }

  public record Change(String component, Double score, String reason, int version) {}

  public void dieuChinh(String id, Change change, YeuCauPhucKhao appeal) {
    var report = db.lock(BaoCaoTongKet.class, id);
    var data = reports.chiTiet(id);
    check(report.version == change.version, "Sai phiên bản bảng điểm");
    var part =
        found(
            data.parts().stream()
                .filter(x -> x.id.equals(change.component))
                .findFirst()
                .orElse(null));
    if (appeal != null)
      allow(
          data.grades().stream()
              .anyMatch(
                  g -> g.memberId.equals(appeal.senderId) && g.id.equals(part.individualGradeId)));
    if (part.value.equals(need(change.score))) return;
    db.add(
        report.dieuChinhDiem(
            part, change.score, actor.user(), change.reason, appeal == null ? null : appeal.id));
    if (part.teamGradeId != null) data.team().commonScore = part.value;
    double weight = JSON.readTree(report.sourceSnapshot).get("teamWeight").asDouble();
    for (var g : data.grades()) {
      var values = data.parts().stream()
          .filter(x -> g.id.equals(x.individualGradeId))
          .collect(java.util.stream.Collectors.toMap(x -> x.type, x -> x.value));
      g.totalScore = values.containsKey("PROGRESS")
          ? TinhDiemTheoHocPhan.demo(values.get("PROGRESS"), values.get("TEAMWORK"), values.get("PEER"))
          : policy.tinh(data.team().commonScore, values.get("PEER"), weight);
    }
    em.lock(report, jakarta.persistence.LockModeType.PESSIMISTIC_FORCE_INCREMENT);
  }
}
