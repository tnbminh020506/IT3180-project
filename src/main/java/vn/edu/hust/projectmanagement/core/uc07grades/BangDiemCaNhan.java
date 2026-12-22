package vn.edu.hust.projectmanagement.core.uc07grades;

import vn.edu.hust.projectmanagement.core.shared.Rules;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.List;

@Entity(name = "RowBangDiemCaNhan")
@Table(name = "tm_individual_grade")
public class BangDiemCaNhan {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "team_grade_id")
  public String teamGradeId;

  @Column(name = "member_id")
  public String memberId;

  @Column(name = "total_score")
  public Double totalScore;

  public List<DiemThanhPhan> layDiemThanhPhan(List<DiemThanhPhan> components) {
    return components.stream()
        .filter(c -> id.equals(c.individualGradeId) || teamGradeId.equals(c.teamGradeId))
        .toList();
  }
}
