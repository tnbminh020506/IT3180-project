package vn.edu.hust.projectmanagement.core.uc07grades;

import static vn.edu.hust.projectmanagement.core.shared.Rules.*;

import vn.edu.hust.projectmanagement.core.shared.Rules;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowDiemThanhPhan")
@Table(name = "tm_grade_component")
public class DiemThanhPhan {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "individual_grade_id")
  public String individualGradeId;

  @Column(name = "team_grade_id")
  public String teamGradeId;

  @Column(name = "type")
  public String type;

  @Column(name = "value")
  public Double value;

  @Column(name = "source_status")
  public String sourceStatus;

  public void kiemTraThangDiem(double score) {
    check(score >= 0 && score <= 10, "Điểm phải từ 0 đến 10");
  }
}
