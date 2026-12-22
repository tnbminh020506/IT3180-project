package vn.edu.hust.projectmanagement.core.uc07grades;

import vn.edu.hust.projectmanagement.core.shared.Rules;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity(name = "RowDieuChinhDiem")
@Table(name = "tm_grade_adjustment")
public class DieuChinhDiem {

  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "component_id")
  public String componentId;

  @Column(name = "appeal_id")
  public String appealId;

  @Column(name = "old_score")
  public Double oldScore;

  @Column(name = "new_score")
  public Double newScore;

  @Column(name = "reason")
  public String reason;

  @Column(name = "changed_by")
  public String changedBy;

  @Column(name = "at")
  public Instant at;
}
