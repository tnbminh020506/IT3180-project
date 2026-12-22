package vn.edu.hust.projectmanagement.core.uc06review;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity(name = "RowCriterionResult")
@Table(name = "tm_criterion_result")
public class CriterionResult {
  @Id
  @Column(name = "id")
  public String id = Rules.id();

  @Column(name = "result_id")
  public String resultId;

  @Column(name = "criterion_id")
  public String criterionId;

  @Column(name = "aggregate_score")
  public Double aggregateScore;

  @Column(name = "valid_review_count")
  public int validReviewCount;
}
