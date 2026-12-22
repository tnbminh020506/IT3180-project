package vn.edu.hust.projectmanagement.core;

import static vn.edu.hust.projectmanagement.core.Rules.*;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowBangDiemNhom")
@Table(name = "tm_team_grade")
public class BangDiemNhom {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "report_id")
  public String reportId;

  @Column(name = "team_id")
  public String teamId;

  @Column(name = "common_score")
  public Double commonScore;

  public boolean diemDaCongBo(BaoCaoTongKet report) {
    return report.id.equals(reportId) && report.publishedAt != null;
  }
}
