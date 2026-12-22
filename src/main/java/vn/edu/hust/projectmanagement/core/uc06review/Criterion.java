package vn.edu.hust.projectmanagement.core.uc06review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowCriterion")
@Table(name = "tm_criterion")
public class Criterion {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "round_id")
  public String roundId;

  @Column(name = "name")
  public String name;

  @Column(name = "required")
  public boolean required;

  @Column(name = "max_score")
  public double maxScore;

  @Column(name = "weight")
  public double weight = 1;

  public boolean acceptsScore(Double value) {
    return value != null && value >= 0 && value <= maxScore;
  }
}
