package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.stream.Collectors;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import vn.edu.hust.projectmanagement.core.shared.Rules;
import vn.edu.hust.projectmanagement.core.uc06review.ReviewResult;

@Entity(name = "RowBaoCaoTongKet")
@Table(name = "tm_final_report")
public class BaoCaoTongKet {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "project_id")
  public String projectId;

  @Column(name = "status")
  public String status;

  @Column(name = "published_at")
  public Instant publishedAt;
  @Column(name = "appeal_until")
  public Instant appealUntil;

  @Version
  @Column(name = "version")
  public int version;

  @com.fasterxml.jackson.annotation.JsonRawValue
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "source_snapshot")
  public String sourceSnapshot;

  @Column(name = "captured_at")
  public Instant capturedAt;

  @com.fasterxml.jackson.annotation.JsonRawValue
  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "missing_data")
  public String missingData;

  public void ghiKetQua(String p, AnhChupNguonDiem snapshot) {
    projectId = p;
    status = "DRAFT";
    capturedAt = snapshot.at();
    sourceSnapshot = json(snapshot);
    missingData =
        json(
            snapshot.reviews().stream()
                .filter(ReviewResult::hasMissingReviews)
                .collect(
                    Collectors.toMap(
                        r -> r.memberId, r -> r.expectedReviewCount - r.receivedCount)));
  }

  public void congBoTamThoi(Instant at) {
    check("DRAFT".equals(status), "Đã công bố");
    publishedAt = at;
    status = "PUBLISHED";
  }

  public DieuChinhDiem dieuChinhDiem(
      DiemThanhPhan component, double score, String user, String why, String appeal) {
    component.kiemTraThangDiem(score);
    var d = new DieuChinhDiem();
    d.componentId = component.id;
    d.oldScore = component.value;
    d.newScore = score;
    d.reason = need(why);
    d.appealId = appeal;
    d.changedBy = user;
    d.at = now();
    component.value = score;
    component.sourceStatus = "ADJUSTED";
    return d;
  }
}
